package aar.websocket.presentation;

import aar.websocket.application.ZoneState;
import aar.websocket.application.ZoneStatePublisher;
import aar.websocket.domain.Zone;
import jakarta.websocket.Session;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

// Knows which WebSocket sessions are open and which zone each one has chosen, and delivers
// the application's messages to them. This is how information leaves the application.
public final class WebSocketZoneNotifier implements ZoneStatePublisher {

    private static final Logger LOGGER = Logger.getLogger(WebSocketZoneNotifier.class.getName());

    // Connected, but no zone chosen yet: they receive only the list of zones
    private final Set<Session> sessionsWithoutZone = ConcurrentHashMap.newKeySet();
    private final Map<String, Set<Session>> sessionsByZone = new ConcurrentHashMap<>();

    public void addSession(Session session) {
        sessionsWithoutZone.add(session);
    }

    public void joinZone(Session session, String zoneId) {
        sessionsWithoutZone.remove(session);
        sessionsByZone.computeIfAbsent(zoneId, zone -> ConcurrentHashMap.newKeySet()).add(session);
    }

    // Only the session goes away; the zone's panel is not touched
    public void removeSession(Session session) {
        sessionsWithoutZone.remove(session);
        for (Set<Session> sessions : sessionsByZone.values()) {
            sessions.remove(session);
        }
    }

    @Override
    public void publishZoneState(ZoneState state) {
        Set<Session> sessions = sessionsByZone.get(state.zoneId());
        if (sessions == null) {
            return; // nobody has opened this zone yet
        }
        String message = JsonMessages.zoneState(state);
        for (Session session : sessions) {
            send(session, message);
        }
    }

    @Override
    public void publishZones(List<Zone> zones) {
        String message = JsonMessages.zones(zones);
        for (Session session : sessionsWithoutZone) {
            send(session, message);
        }
    }

    @Override
    public void publishCatalogUnavailable() {
        String message = JsonMessages.error("Parking service unavailable, showing the last known data");
        for (Session session : sessionsWithoutZone) {
            send(session, message);
        }
        for (Set<Session> sessions : sessionsByZone.values()) {
            for (Session session : sessions) {
                send(session, message);
            }
        }
    }

    // The poller thread and the WebSocket threads can send to the same session at the same time,
    // and a session's basic remote does not allow two sends at once, so sends are synchronized per session.
    // A session that cannot receive is dropped: one broken browser never stops the others.
    public void send(Session session, String message) {
        if (!session.isOpen()) {
            removeSession(session);
            return;
        }
        try {
            synchronized (session) {
                session.getBasicRemote().sendText(message);
            }
        } catch (IOException | IllegalStateException e) {
            LOGGER.log(Level.FINE, "Dropping a session that cannot receive messages", e);
            removeSession(session);
        }
    }
}
