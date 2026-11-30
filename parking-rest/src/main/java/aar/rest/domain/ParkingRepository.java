package aar.rest.domain;

import java.util.List;
import java.util.Optional;

// What the application needs from storage; infrastructure decides how (memory, database...)
public interface ParkingRepository {

    // Stores a new parking and returns it with its assigned ID
    Parking add(Parking parking);

    Optional<Parking> findById(long id);

    List<Parking> findAll();

    // Returns false when there was no parking with this ID
    boolean deleteById(long id);

    // Updates a stored parking; does nothing if it was deleted in the meantime
    void replaceIfPresent(Parking parking);
}
