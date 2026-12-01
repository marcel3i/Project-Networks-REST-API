package aar.rest.application;

import aar.rest.domain.Parking;
import aar.rest.domain.ParkingRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.random.RandomGenerator;

// Use case "cars come and go": one simulation cycle changes the free spaces of every parking
// by a random amount between -MAX_CHANGE and +MAX_CHANGE. How often it runs is not decided here.
public final class AvailabilitySimulator {

    static final int MAX_CHANGE = 5;

    private final ParkingRepository parkingRepository;
    private final Clock clock;
    // Injected, so tests can use a seeded generator and get repeatable results
    private final RandomGenerator random;

    public AvailabilitySimulator(ParkingRepository parkingRepository, Clock clock, RandomGenerator random) {
        this.parkingRepository = parkingRepository;
        this.clock = clock;
        this.random = random;
    }

    public void runCycle() {
        Instant now = clock.instant(); // one timestamp for the whole cycle
        for (Parking parking : parkingRepository.findAll()) {
            int change = random.nextInt(-MAX_CHANGE, MAX_CHANGE + 1); // upper bound is exclusive
            // Parking keeps the result between 0 and capacity and always moves the timestamp
            parkingRepository.replaceIfPresent(parking.withAvailabilityChange(change, now));
        }
    }
}
