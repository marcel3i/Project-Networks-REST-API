package aar.rest.domain;

import java.time.Instant;

// Immutable: every change returns a new Parking. The scheduler thread and the HTTP threads
// share these objects, and an object that never changes needs no locking to be read safely.
public final class Parking {

    // Marks a parking that has not been stored yet; the repository assigns the real ID
    public static final long NO_ID = 0;

    private static final int MAX_NAME_LENGTH = 100;

    private final long id;
    private final String name;
    private final String zoneId;
    private final int capacity;
    private final int availableSpaces;
    private final Instant lastUpdated;

    private Parking(long id, String name, String zoneId, int capacity, int availableSpaces, Instant lastUpdated) {
        this.id = id;
        this.name = name;
        this.zoneId = zoneId;
        this.capacity = capacity;
        this.availableSpaces = availableSpaces;
        this.lastUpdated = lastUpdated;
    }

    // A newly registered parking starts with all of its spaces available
    public static Parking register(String name, String zoneId, int capacity, Instant now) {
        if (name == null || name.isBlank()) {
            throw new InvalidParkingException("Name is required");
        }
        if (name.strip().length() > MAX_NAME_LENGTH) {
            throw new InvalidParkingException("Name must have at most " + MAX_NAME_LENGTH + " characters");
        }
        if (zoneId == null || zoneId.isBlank()) {
            throw new InvalidParkingException("Zone is required");
        }
        if (capacity <= 0) {
            throw new InvalidParkingException("Capacity must be a positive integer, got: " + capacity);
        }
        return new Parking(NO_ID, name.strip(), zoneId, capacity, capacity, now);
    }

    // Used only by the repository when it stores a new parking
    public Parking withId(long newId) {
        return new Parking(newId, name, zoneId, capacity, availableSpaces, lastUpdated);
    }

    // The result is kept between 0 and capacity; the timestamp moves even if the spaces do not change
    public Parking withAvailabilityChange(int delta, Instant now) {
        int changed = Math.max(0, Math.min(capacity, availableSpaces + delta));
        return new Parking(id, name, zoneId, capacity, changed, now);
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getZoneId() {
        return zoneId;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getAvailableSpaces() {
        return availableSpaces;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }
}
