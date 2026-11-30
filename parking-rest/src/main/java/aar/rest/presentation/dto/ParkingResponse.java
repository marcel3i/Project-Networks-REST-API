package aar.rest.presentation.dto;

import aar.rest.domain.Parking;

import java.time.Instant;

// What a parking looks like in the API's JSON. Kept apart from the domain class,
// so the domain can change without breaking the clients of the API.
public record ParkingResponse(long id, String name, String zone, int capacity,
                              int availableSpaces, Instant lastUpdated) {

    public static ParkingResponse from(Parking parking) {
        return new ParkingResponse(
                parking.getId(),
                parking.getName(),
                parking.getZoneId(),
                parking.getCapacity(),
                parking.getAvailableSpaces(),
                parking.getLastUpdated());
    }
}
