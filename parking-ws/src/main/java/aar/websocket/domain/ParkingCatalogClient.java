package aar.websocket.domain;

import java.util.List;

// Where the parking catalogue comes from. Infrastructure implements it with HTTP calls to the
// REST service, but the application only sees this interface (and tests use a fake one).
public interface ParkingCatalogClient {

    List<Zone> fetchZones();

    List<Parking> fetchParkings();
}
