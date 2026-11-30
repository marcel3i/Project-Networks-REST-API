package aar.rest.domain;

// Thrown when parking data breaks a business rule (blank name, capacity not positive, unknown zone...)
public final class InvalidParkingException extends RuntimeException {

    public InvalidParkingException(String message) {
        super(message);
    }
}
