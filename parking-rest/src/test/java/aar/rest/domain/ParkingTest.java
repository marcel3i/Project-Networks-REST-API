package aar.rest.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParkingTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-01T10:00:05Z");

    @Test
    void newParkingStartsWithAllSpacesAvailable() {
        Parking parking = Parking.register("Port", "SOUTH", 250, T0);

        assertEquals(250, parking.getAvailableSpaces());
        assertEquals(T0, parking.getLastUpdated());
    }

    @Test
    void rejectsInvalidData() {
        assertThrows(InvalidParkingException.class, () -> Parking.register(null, "SOUTH", 10, T0));
        assertThrows(InvalidParkingException.class, () -> Parking.register("  ", "SOUTH", 10, T0));
        assertThrows(InvalidParkingException.class, () -> Parking.register("Port", "", 10, T0));
        assertThrows(InvalidParkingException.class, () -> Parking.register("Port", "SOUTH", 0, T0));
        assertThrows(InvalidParkingException.class, () -> Parking.register("Port", "SOUTH", -5, T0));
    }

    @Test
    void availabilityNeverGoesBelowZero() {
        Parking parking = Parking.register("Serrallo", "SOUTH", 40, T0)
                .withAvailabilityChange(-38, T0)
                .withAvailabilityChange(-5, T1);

        assertEquals(0, parking.getAvailableSpaces());
    }

    @Test
    void availabilityNeverExceedsCapacity() {
        Parking parking = Parking.register("Serrallo", "SOUTH", 40, T0)
                .withAvailabilityChange(5, T1);

        assertEquals(40, parking.getAvailableSpaces());
    }

    @Test
    void timestampMovesEvenWhenSpacesDoNotChange() {
        // Already full, so +5 is cut back to capacity, but the cycle still counts as an update
        Parking parking = Parking.register("Serrallo", "SOUTH", 40, T0)
                .withAvailabilityChange(5, T1);

        assertEquals(T1, parking.getLastUpdated());
    }
}
