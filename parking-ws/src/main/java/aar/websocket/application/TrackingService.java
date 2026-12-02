package aar.websocket.application;

import aar.websocket.domain.CatalogUnavailableException;
import aar.websocket.domain.Parking;
import aar.websocket.domain.ParkingCatalogClient;
import aar.websocket.domain.TrackingPanel;
import aar.websocket.domain.TrackingPanelRepository;
import aar.websocket.domain.Zone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Logger;

// Use cases of the WebSocket application: refresh the catalogue, track and untrack parkings,
// and give each zone its current state. Knows nothing about WebSockets, JSON or HTTP.
//
// Concurrency: the polling thread and many WebSocket threads call this service at the same time.
// - The catalogue is never changed in place: each poll builds a new map and swaps the reference
//   (volatile), so a reader always sees one complete catalogue.
// - Each change to a panel, together with building and publishing its new state, runs while holding
//   that panel's lock. So the states of one zone are published in the same order as the changes,
//   and an older state can never overwrite a newer one in the browsers.
public final class TrackingService {

    private static final Logger LOGGER = Logger.getLogger(TrackingService.class.getName());

    private final ParkingCatalogClient catalogClient;
    private final TrackingPanelRepository panelRepository;
    private final ZoneStatePublisher publisher;

    // Results of the last successful poll, kept if the REST service becomes unavailable
    private volatile List<Zone> zones = List.of();
    private volatile Map<Long, Parking> catalogue = Map.of();

    public TrackingService(ParkingCatalogClient catalogClient, TrackingPanelRepository panelRepository,
                           ZoneStatePublisher publisher) {
        this.catalogClient = catalogClient;
        this.panelRepository = panelRepository;
        this.publisher = publisher;
    }

    // Called by the poller every N seconds, whatever the number of connected users
    public void refreshCatalog() {
        Map<Long, Parking> fresh = new LinkedHashMap<>();
        try {
            // Zones are predefined, so they are read once; if the REST service was down at start-up, they are retried here
            if (zones.isEmpty()) {
                zones = List.copyOf(catalogClient.fetchZones());
                publisher.publishZones(zones);
            }
            for (Parking parking : catalogClient.fetchParkings()) {
                fresh.put(parking.id(), parking);
            }
        } catch (CatalogUnavailableException e) {
            LOGGER.warning("Parking service unavailable, keeping the last data: " + e.getMessage());
            publisher.publishCatalogUnavailable();
            return;
        }
        catalogue = Collections.unmodifiableMap(fresh);

        // Deleted parkings leave every panel; new ones are already in the catalogue
        for (Zone zone : zones) {
            TrackingPanel panel = panelRepository.panelOf(zone.id());
            synchronized (panel) {
                panel.retainOnly(fresh.keySet());
                publisher.publishZoneState(buildState(panel));
            }
        }
    }

    public List<Zone> getZones() {
        return zones;
    }

    public boolean isKnownZone(String zoneId) {
        for (Zone zone : zones) {
            if (zone.id().equals(zoneId)) {
                return true;
            }
        }
        return false;
    }

    // Gives the current state of the zone to one recipient (a user who has just chosen the zone).
    // The recipient runs under the panel's lock, so no newer state can be published before it.
    public void deliverZoneState(String zoneId, Consumer<ZoneState> recipient) {
        requireKnownZone(zoneId);
        TrackingPanel panel = panelRepository.panelOf(zoneId);
        synchronized (panel) {
            recipient.accept(buildState(panel));
        }
    }

    // Adding a parking that is already tracked changes nothing, so there are no duplicates
    public void track(String zoneId, long parkingId) {
        TrackingPanel panel = panelForParkingOfZone(zoneId, parkingId);
        synchronized (panel) {
            if (panel.track(parkingId)) {
                publisher.publishZoneState(buildState(panel));
            }
        }
    }

    public void untrack(String zoneId, long parkingId) {
        TrackingPanel panel = panelForParkingOfZone(zoneId, parkingId);
        synchronized (panel) {
            if (panel.untrack(parkingId)) {
                publisher.publishZoneState(buildState(panel));
            }
        }
    }

    // The server checks the rules itself; a modified browser cannot touch another zone's panel.
    // The check uses the catalogue of the last poll, so user actions never cause extra REST requests.
    private TrackingPanel panelForParkingOfZone(String zoneId, long parkingId) {
        requireKnownZone(zoneId);
        Parking parking = catalogue.get(parkingId);
        if (parking == null) {
            throw new OperationNotAllowedException("Parking " + parkingId + " does not exist");
        }
        if (!parking.zoneId().equals(zoneId)) {
            throw new OperationNotAllowedException("Parking " + parkingId + " does not belong to zone " + zoneId);
        }
        return panelRepository.panelOf(zoneId);
    }

    private void requireKnownZone(String zoneId) {
        if (!isKnownZone(zoneId)) {
            throw new OperationNotAllowedException("Unknown zone: " + zoneId);
        }
    }

    private ZoneState buildState(TrackingPanel panel) {
        Map<Long, Parking> current = catalogue; // read once: the same catalogue for the whole state

        List<Parking> zoneCatalogue = new ArrayList<>();
        for (Parking parking : current.values()) {
            if (parking.zoneId().equals(panel.getZoneId())) {
                zoneCatalogue.add(parking);
            }
        }
        List<Parking> tracked = new ArrayList<>();
        for (long id : panel.getTrackedIds()) {
            Parking parking = current.get(id);
            if (parking != null) {
                tracked.add(parking);
            }
        }
        return new ZoneState(panel.getZoneId(), List.copyOf(zoneCatalogue), List.copyOf(tracked));
    }
}
