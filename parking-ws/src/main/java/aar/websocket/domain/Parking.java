package aar.websocket.domain;

import java.time.Instant;

// A parking as the REST service reported it in the last poll: a read-only snapshot.
// This application never changes parkings; it only decides which ones each zone tracks.
public record Parking(long id, String name, String zoneId, int capacity, int availableSpaces, Instant lastUpdated) {
}
