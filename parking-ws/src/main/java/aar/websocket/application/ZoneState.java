package aar.websocket.application;

import aar.websocket.domain.Parking;

import java.util.List;

// Everything a user of a zone sees: the parkings of the zone and the shared tracking panel.
// It is always sent whole, so a client can never drift away from the server state.
public record ZoneState(String zoneId, List<Parking> catalogue, List<Parking> tracked) {
}
