package aar.websocket.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// The tracking panel of one zone, shared by every user connected to that zone.
// It stores only parking IDs; the current data of each parking comes from the latest catalogue.
// Several WebSocket threads and the polling thread use the same panel, so every method is synchronized.
public final class TrackingPanel {

    private final String zoneId;
    // A set, so tracking the same parking twice cannot create a duplicate; linked, so the panel
    // keeps the order in which parkings were added
    private final Set<Long> trackedIds = new LinkedHashSet<>();

    public TrackingPanel(String zoneId) {
        this.zoneId = zoneId;
    }

    public String getZoneId() {
        return zoneId;
    }

    // Returns false if the parking was already tracked (nothing changes)
    public synchronized boolean track(long parkingId) {
        return trackedIds.add(parkingId);
    }

    // Returns false if the parking was not tracked (nothing changes)
    public synchronized boolean untrack(long parkingId) {
        return trackedIds.remove(parkingId);
    }

    // Drops every tracked parking that no longer exists in the catalogue
    public synchronized boolean retainOnly(Set<Long> existingIds) {
        return trackedIds.retainAll(existingIds);
    }

    // A copy, so the caller can read it while other threads change the panel
    public synchronized List<Long> getTrackedIds() {
        return new ArrayList<>(trackedIds);
    }
}
