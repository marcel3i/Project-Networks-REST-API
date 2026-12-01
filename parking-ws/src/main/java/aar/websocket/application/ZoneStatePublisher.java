package aar.websocket.application;

import aar.websocket.domain.Zone;

import java.util.List;

// How the application tells connected users that something changed. The presentation layer
// implements it with WebSockets; the application does not know about sessions or JSON.
public interface ZoneStatePublisher {

    // To every user connected to state.zoneId()
    void publishZoneState(ZoneState state);

    // To users who have not chosen a zone yet (the zones arrived late from the REST service)
    void publishZones(List<Zone> zones);

    // To every user: the last data is kept, but it may be out of date
    void publishCatalogUnavailable();
}
