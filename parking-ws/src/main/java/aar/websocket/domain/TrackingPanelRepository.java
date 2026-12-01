package aar.websocket.domain;

// Where the tracking panels live; infrastructure decides how (memory, database...)
public interface TrackingPanelRepository {

    // The panel of the zone; an empty one is created the first time a zone is used
    TrackingPanel panelOf(String zoneId);
}
