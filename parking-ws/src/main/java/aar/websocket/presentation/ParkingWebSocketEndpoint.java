package aar.websocket.presentation;

import jakarta.json.Json;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;

import java.io.IOException;

// Connections to ws://host:port/parking-ws/actions are handled here.
// Skeleton only: greets the client so we can check the channel works end to end.
@ServerEndpoint("/actions")
public class ParkingWebSocketEndpoint {

    @OnOpen
    public void onOpen(Session session) throws IOException {
        String hello = Json.createObjectBuilder()
                .add("action", "connected")
                .build()
                .toString();
        session.getBasicRemote().sendText(hello);
    }
}
