package aar.websocket.application;

import aar.websocket.domain.CatalogUnavailableException;
import aar.websocket.domain.Parking;
import aar.websocket.domain.ParkingCatalogClient;
import aar.websocket.domain.Zone;
import aar.websocket.infrastructure.persistence.InMemoryTrackingPanelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrackingServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    private final FakeCatalogClient client = new FakeCatalogClient();
    private final RecordingPublisher publisher = new RecordingPublisher();
    private final TrackingService service =
            new TrackingService(client, new InMemoryTrackingPanelRepository(), publisher);

    @BeforeEach
    void loadCatalogue() {
        client.zones = List.of(new Zone("NORTH", "North"), new Zone("SOUTH", "South"));
        client.parkings = List.of(parking(1, "NORTH"), parking(2, "NORTH"), parking(3, "SOUTH"));
        service.refreshCatalog();
        publisher.states.clear();
    }

    @Test
    void zoneStateHasOnlyTheParkingsOfThatZone() {
        ZoneState state = stateOf("NORTH");

        assertEquals(2, state.catalogue().size());
        assertTrue(state.tracked().isEmpty());
    }

    @Test
    void trackingTwiceDoesNotCreateDuplicates() {
        service.track("NORTH", 1);
        service.track("NORTH", 1);

        assertEquals(List.of(1L), trackedIds(stateOf("NORTH")));
        assertEquals(1, publisher.states.size(), "the second track changes nothing, so nothing is published");
    }

    @Test
    void panelIsSharedInsideTheZoneAndSeparateBetweenZones() {
        service.track("NORTH", 2);

        assertEquals(List.of(2L), trackedIds(stateOf("NORTH")));
        assertTrue(stateOf("SOUTH").tracked().isEmpty());
        assertEquals("NORTH", publisher.states.get(0).zoneId(), "the change goes to the users of NORTH");
    }

    @Test
    void parkingOfAnotherZoneOrUnknownParkingIsRejected() {
        assertThrows(OperationNotAllowedException.class, () -> service.track("NORTH", 3));
        assertThrows(OperationNotAllowedException.class, () -> service.track("NORTH", 99));
        assertThrows(OperationNotAllowedException.class, () -> service.untrack("NORTH", 3));
    }

    @Test
    void unknownZoneIsRejected() {
        assertThrows(OperationNotAllowedException.class, () -> service.track("MARS", 1));
        assertThrows(OperationNotAllowedException.class, () -> service.deliverZoneState("MARS", state -> { }));
    }

    @Test
    void deletedParkingLeavesCatalogueAndPanelInTheNextCycle() {
        service.track("NORTH", 1);
        service.track("NORTH", 2);

        client.parkings = List.of(parking(2, "NORTH"), parking(3, "SOUTH")); // parking 1 deleted in REST
        service.refreshCatalog();

        ZoneState north = stateOf("NORTH");
        assertEquals(1, north.catalogue().size());
        assertEquals(List.of(2L), trackedIds(north));
    }

    @Test
    void whenRestIsDownTheLastStateIsKeptAndUsersAreWarned() {
        service.track("NORTH", 1);

        client.available = false;
        service.refreshCatalog();

        assertEquals(1, publisher.unavailableWarnings);
        assertEquals(List.of(1L), trackedIds(stateOf("NORTH")));
    }

    @Test
    void zonesAreRetriedIfTheyCouldNotBeReadAtStartUp() {
        FakeCatalogClient lateClient = new FakeCatalogClient();
        RecordingPublisher latePublisher = new RecordingPublisher();
        TrackingService lateService = new TrackingService(lateClient, new InMemoryTrackingPanelRepository(), latePublisher);

        lateClient.available = false;
        lateService.refreshCatalog();
        assertTrue(lateService.getZones().isEmpty());

        lateClient.available = true;
        lateClient.zones = List.of(new Zone("NORTH", "North"));
        lateService.refreshCatalog();
        assertTrue(lateService.isKnownZone("NORTH"));
        assertEquals(1, latePublisher.zoneLists.size(), "users waiting for zones receive them");
    }

    private ZoneState stateOf(String zoneId) {
        List<ZoneState> received = new ArrayList<>();
        service.deliverZoneState(zoneId, received::add);
        return received.get(0);
    }

    private static List<Long> trackedIds(ZoneState state) {
        List<Long> ids = new ArrayList<>();
        for (Parking parking : state.tracked()) {
            ids.add(parking.id());
        }
        return ids;
    }

    private static Parking parking(long id, String zoneId) {
        return new Parking(id, "Parking " + id, zoneId, 100, 50, NOW);
    }

    private static final class FakeCatalogClient implements ParkingCatalogClient {
        List<Zone> zones = List.of();
        List<Parking> parkings = List.of();
        boolean available = true;

        @Override
        public List<Zone> fetchZones() {
            if (!available) {
                throw new CatalogUnavailableException("REST service is down");
            }
            return zones;
        }

        @Override
        public List<Parking> fetchParkings() {
            if (!available) {
                throw new CatalogUnavailableException("REST service is down");
            }
            return parkings;
        }
    }

    private static final class RecordingPublisher implements ZoneStatePublisher {
        final List<ZoneState> states = new ArrayList<>();
        final List<List<Zone>> zoneLists = new ArrayList<>();
        int unavailableWarnings;

        @Override
        public void publishZoneState(ZoneState state) {
            states.add(state);
        }

        @Override
        public void publishZones(List<Zone> zones) {
            zoneLists.add(zones);
        }

        @Override
        public void publishCatalogUnavailable() {
            unavailableWarnings++;
        }
    }
}
