package aar.rest.infrastructure.persistence;

import aar.rest.domain.Parking;
import aar.rest.domain.ParkingRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

// Shared by every HTTP thread and the availability scheduler, so it must be thread-safe
public final class InMemoryParkingRepository implements ParkingRepository {

    private final Map<Long, Parking> parkings = new ConcurrentHashMap<>();
    // Two parkings registered at the same moment still get different IDs
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Parking add(Parking parking) {
        Parking stored = parking.withId(nextId.getAndIncrement());
        parkings.put(stored.getId(), stored);
        return stored;
    }

    @Override
    public Optional<Parking> findById(long id) {
        return Optional.ofNullable(parkings.get(id));
    }

    @Override
    public List<Parking> findAll() {
        // A copy: the caller gets the catalogue as it was at this moment
        List<Parking> all = new ArrayList<>(parkings.values());
        // The map keeps no order; the catalogue is listed oldest first
        all.sort((a, b) -> Long.compare(a.getId(), b.getId()));
        return all;
    }

    @Override
    public boolean deleteById(long id) {
        return parkings.remove(id) != null;
    }

    @Override
    public void replaceIfPresent(Parking parking) {
        // Atomic check-and-replace: a parking deleted during an update cycle is not brought back
        parkings.computeIfPresent(parking.getId(), (id, old) -> parking);
    }
}
