package aar.rest.infrastructure.persistence;

import aar.rest.domain.Parking;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryParkingRepositoryTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");

    private final InMemoryParkingRepository repository = new InMemoryParkingRepository();

    @Test
    void assignsIncreasingIds() {
        Parking first = repository.add(Parking.register("A", "NORTH", 10, T0));
        Parking second = repository.add(Parking.register("B", "NORTH", 10, T0));

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
    }

    @Test
    void replaceDoesNotBringBackDeletedParking() {
        Parking stored = repository.add(Parking.register("A", "NORTH", 10, T0));
        repository.deleteById(stored.getId());

        // What the scheduler would do with a copy it read before the delete
        repository.replaceIfPresent(stored.withAvailabilityChange(-3, T0));

        assertTrue(repository.findById(stored.getId()).isEmpty());
    }

    @Test
    void deletingUnknownIdReturnsFalse() {
        assertFalse(repository.deleteById(42));
    }
}
