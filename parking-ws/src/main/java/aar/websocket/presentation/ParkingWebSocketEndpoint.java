package aar.websocket.presentation;

import aar.websocket.application.OperationNotAllowedException;
import aar.websocket.application.TrackingService;
import aar.websocket.infrastructure.composition.CompositionRoot;
import jakarta.json.Json;
import jakarta.json.JsonException;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;

import java.io.StringReader;
import java.util.logging.Level;
import java.util.logging.Logger;

// Connections to ws://host:port/parking-ws/actions. This is how information enters the application:
// the endpoint reads the browser's message, calls TrackingService and reports problems to the sender.
//
// Messages from the browser (JSON, with an "action" field as in the course example):
//   {"action": "selectZone", "zone": "NORTH"}   once per connection; reload the page to change zone
//   {"action": "track",      "parkingId": 3}    only after selectZone, only parkings of that zone
//   {"action": "untrack",    "parkingId": 3}
// A wrong or disallowed message gets an "error" message back to its sender only; nobody else notices.
@ServerEndpoint("/actions")
public class ParkingWebSocketEndpoint {

    private static final Logger LOGGER = Logger.getLogger(ParkingWebSocketEndpoint.class.getName());
    // Key under which a session remembers its zone
    private static final String ZONE = "zone";

    private static final TrackingService trackingService = CompositionRoot.getTrackingService();
    private static final WebSocketZoneNotifier notifier = CompositionRoot.getNotifier();

    @OnOpen
    public void onOpen(Session session) {
        notifier.addSession(session);
        // Before choosing a zone the user gets only the list of zones: no parking data
        notifier.send(session, JsonMessages.zones(trackingService.getZones()));
    }

    @OnMessage
    public void onMessage(String text, Session session) {
        try {
            JsonObject message = parse(text);
            String action = requiredString(message, "action");
            switch (action) {
                case "selectZone" -> selectZone(session, requiredString(message, "zone"));
                case "track" -> trackingService.track(zoneOf(session), requiredId(message, "parkingId"));
                case "untrack" -> trackingService.untrack(zoneOf(session), requiredId(message, "parkingId"));
                default -> throw new InvalidMessageException("Unknown action: " + action);
            }
        } catch (InvalidMessageException | OperationNotAllowedException e) {
            notifier.send(session, JsonMessages.error(e.getMessage()));
        } catch (RuntimeException e) {
            // A bug, not a user mistake: log it, tell only this user, keep the connection and the service
            LOGGER.log(Level.WARNING, "Unexpected error while handling a WebSocket message", e);
            notifier.send(session, JsonMessages.error("Internal error"));
        }
    }

    @OnClose
    public void onClose(Session session) {
        notifier.removeSession(session); // the zone's panel stays as it is
    }

    @OnError
    public void onError(Session session, Throwable error) {
        // Usually a browser that disappeared without closing the connection
        LOGGER.log(Level.FINE, "WebSocket error", error);
        notifier.removeSession(session);
    }

    private void selectZone(Session session, String zoneId) {
        if (session.getUserProperties().containsKey(ZONE)) {
            throw new InvalidMessageException("Zone already selected; reload the page to change it");
        }
        if (!trackingService.isKnownZone(zoneId)) {
            throw new OperationNotAllowedException("Unknown zone: " + zoneId);
        }
        session.getUserProperties().put(ZONE, zoneId);
        // Join first, then send the current state: whatever is published in between reaches this
        // session too, and deliverZoneState makes sure no newer state is sent before this one
        notifier.joinZone(session, zoneId);
        trackingService.deliverZoneState(zoneId, state -> notifier.send(session, JsonMessages.zoneState(state)));
    }

    private static String zoneOf(Session session) {
        Object zone = session.getUserProperties().get(ZONE);
        if (zone == null) {
            throw new InvalidMessageException("Select a zone first");
        }
        return (String) zone;
    }

    private static JsonObject parse(String text) {
        try (JsonReader reader = Json.createReader(new StringReader(text))) {
            return reader.readObject();
        } catch (JsonException e) {
            throw new InvalidMessageException("Message is not a JSON object");
        }
    }

    private static String requiredString(JsonObject message, String field) {
        JsonValue value = message.get(field);
        if (value instanceof JsonString string) {
            return string.getString();
        }
        throw new InvalidMessageException("Field '" + field + "' must be a text");
    }

    private static long requiredId(JsonObject message, String field) {
        JsonValue value = message.get(field);
        if (value instanceof JsonNumber number && number.isIntegral()) {
            try {
                return number.longValueExact();
            } catch (ArithmeticException e) {
                // too large for an ID; reported below
            }
        }
        throw new InvalidMessageException("Field '" + field + "' must be a whole number");
    }

    // A message that does not follow the protocol; its text is sent back to the sender
    private static final class InvalidMessageException extends RuntimeException {
        InvalidMessageException(String message) {
            super(message);
        }
    }
}
