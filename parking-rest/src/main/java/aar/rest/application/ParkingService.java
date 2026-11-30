package aar.rest.application;

import aar.rest.domain.InvalidParkingException;
import aar.rest.domain.Parking;
import aar.rest.domain.ParkingRepository;
import aar.rest.domain.ZoneRepository;

import java.time.Clock;
import java.util.List;

// Use cases of the parking catalogue. Knows nothing about HTTP or about how data is stored.
public final class ParkingService {

    private final ParkingRepository parkingRepository;
    private final ZoneRepository zoneRepository;
    // Injected instead of calling Instant.now(), so tests can control time
    private final Clock clock;

    public ParkingService(ParkingRepository parkingRepository, ZoneRepository zoneRepository, Clock clock) {
        this.parkingRepository = parkingRepository;
        this.zoneRepository = zoneRepository;
        this.clock = clock;
    }

    public Parking register(String name, String zoneId, int capacity) {
        Parking parking = Parking.register(name, zoneId, capacity, clock.instant()); // create the object
        // Zones live in their own repository, so this rule is checked here and not inside Parking
        if (!zoneRepository.exists(zoneId)) {
            throw new InvalidParkingException("Unknown zone: " + zoneId);
        }
        return parkingRepository.add(parking);
    }

    public List<Parking> getAll() {
        return parkingRepository.findAll();
    }

    public Parking getById(long id) {
        return parkingRepository.findById(id)
                .orElseThrow(() -> new ParkingNotFoundException(id));
    }

    public void delete(long id) {
        if (!parkingRepository.deleteById(id)) {
            throw new ParkingNotFoundException(id);
        }
    }
}
