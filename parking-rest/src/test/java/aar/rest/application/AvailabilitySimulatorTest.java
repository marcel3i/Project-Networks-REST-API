package aar.rest.application;

import aar.rest.domain.Parking;
import aar.rest.domain.ParkingRepository;
import aar.rest.infrastructure.persistence.InMemoryParkingRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvailabilitySimulatorTest {

    private static final Instant REGISTERED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant CYCLE_TIME = Instant.parse("2026-12-01T10:00:05Z");

    private final ParkingRepository repository = new InMemoryParkingRepository();
    // A seeded generator gives the same "random" changes on every run
    private final AvailabilitySimulator simulator = new AvailabilitySimulator(
            repository, Clock.fixed(CYCLE_TIME, ZoneOffset.UTC), new Random(42));

    @Test
    void everyCycleUpdatesTheTimestampOfEveryParking() {
        repository.add(Parking.register("Campus", "NORTH", 100, REGISTERED_AT));
        repository.add(Parking.register("Port", "SOUTH", 250, REGISTERED_AT));

        simulator.runCycle();

        for (Parking parking : repository.findAll()) {
            assertEquals(CYCLE_TIME, parking.getLastUpdated());
        }
    }

    @Test
    void changesStayWithinFiveAndWithinCapacity() {
        // Capacity 3 is smaller than the maximum change, so both limits (0 and capacity) are hit often
        long id = repository.add(Parking.register("Small", "NORTH", 3, REGISTERED_AT)).getId();

        for (int cycle = 0; cycle < 200; cycle++) {
            int before = repository.findById(id).orElseThrow().getAvailableSpaces();
            simulator.runCycle();
            int after = repository.findById(id).orElseThrow().getAvailableSpaces();

            assertTrue(Math.abs(after - before) <= AvailabilitySimulator.MAX_CHANGE);
            assertTrue(after >= 0 && after <= 3, "spaces out of range: " + after);
        }
    }
}
