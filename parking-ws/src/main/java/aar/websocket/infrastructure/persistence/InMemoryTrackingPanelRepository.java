package aar.websocket.infrastructure.persistence;

import aar.websocket.domain.TrackingPanel;
import aar.websocket.domain.TrackingPanelRepository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// One panel per zone, kept in memory and shared by all users of the zone.
// Panels live as long as the application: users disconnecting does not change them.
public final class InMemoryTrackingPanelRepository implements TrackingPanelRepository {

    private final Map<String, TrackingPanel> panels = new ConcurrentHashMap<>();

    @Override
    public TrackingPanel panelOf(String zoneId) {
        // Atomic: two users opening an unused zone at the same moment still get the same panel
        return panels.computeIfAbsent(zoneId, TrackingPanel::new);
    }
}
