package aar.rest.application;

public final class ParkingNotFoundException extends RuntimeException {

    public ParkingNotFoundException(long id) {
        super("Parking not found with id " + id);
    }
}
