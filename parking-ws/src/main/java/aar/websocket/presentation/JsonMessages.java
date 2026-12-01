package aar.websocket.presentation;

import aar.websocket.application.ZoneState;
import aar.websocket.domain.Parking;
import aar.websocket.domain.Zone;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;

import java.util.List;

// Builds the JSON messages sent to the browsers. Every message has an "action" field that tells
// the browser what it is, as in the course WebSocket example:
//   {"action": "zones",     "zones": [{"id": "NORTH", "name": "North"}, ...]}
//   {"action": "zoneState", "zone": "NORTH", "catalogue": [parking...], "tracked": [parking...]}
//   {"action": "error",     "message": "..."}          an operation of this user was rejected
//   {"action": "serviceUnavailable", "message": "..."} the data shown may be out of date
// parking = {"id", "name", "zone", "capacity", "availableSpaces", "lastUpdated" (ISO-8601, UTC)}
final class JsonMessages {

    private JsonMessages() {
    }

    static String zones(List<Zone> zones) {
        JsonArrayBuilder array = Json.createArrayBuilder();
        for (Zone zone : zones) {
            array.add(Json.createObjectBuilder()
                    .add("id", zone.id())
                    .add("name", zone.name()));
        }
        return Json.createObjectBuilder()
                .add("action", "zones")
                .add("zones", array)
                .build()
                .toString();
    }

    static String zoneState(ZoneState state) {
        return Json.createObjectBuilder()
                .add("action", "zoneState")
                .add("zone", state.zoneId())
                .add("catalogue", parkings(state.catalogue()))
                .add("tracked", parkings(state.tracked()))
                .build()
                .toString();
    }

    static String error(String message) {
        return Json.createObjectBuilder()
                .add("action", "error")
                .add("message", message)
                .build()
                .toString();
    }

    // Not an error of the user, so it has its own action: the browser shows it until fresh data arrives
    static String serviceUnavailable() {
        return Json.createObjectBuilder()
                .add("action", "serviceUnavailable")
                .add("message", "Parking service unavailable, showing the last known data")
                .build()
                .toString();
    }

    private static JsonArrayBuilder parkings(List<Parking> parkings) {
        JsonArrayBuilder array = Json.createArrayBuilder();
        for (Parking parking : parkings) {
            array.add(Json.createObjectBuilder()
                    .add("id", parking.id())
                    .add("name", parking.name())
                    .add("zone", parking.zoneId())
                    .add("capacity", parking.capacity())
                    .add("availableSpaces", parking.availableSpaces())
                    .add("lastUpdated", parking.lastUpdated().toString()));
        }
        return array;
    }
}
