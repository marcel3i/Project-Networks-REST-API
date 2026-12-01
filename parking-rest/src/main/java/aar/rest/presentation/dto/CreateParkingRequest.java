package aar.rest.presentation.dto;

import java.math.BigDecimal;

// Body of POST /api/parkings, e.g. {"name": "Port", "zone": "SOUTH", "capacity": 250}.
// capacity is read as BigDecimal on purpose: an int would silently turn 12.5 into 12
// and a missing value into 0. The controller checks it is a whole number.
public record CreateParkingRequest(String name, String zone, BigDecimal capacity) {
}
