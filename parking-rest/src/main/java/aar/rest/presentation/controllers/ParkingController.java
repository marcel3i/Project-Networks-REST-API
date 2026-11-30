package aar.rest.presentation.controllers;

import aar.rest.application.ParkingService;
import aar.rest.domain.Parking;
import aar.rest.infrastructure.composition.CompositionRoot;
import aar.rest.presentation.dto.ParkingResponse;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.ArrayList;
import java.util.List;

// Translates HTTP requests into calls to ParkingService; the logic itself lives in the service
@Path("/parkings")
@Produces(MediaType.APPLICATION_JSON)
public class ParkingController {

    private static final ParkingService parkingService = CompositionRoot.getParkingService();

    // GET /api/parkings
    @GET
    public List<ParkingResponse> getAllParkings() {
        List<ParkingResponse> response = new ArrayList<>();
        for (Parking parking : parkingService.getAll()) {
            response.add(ParkingResponse.from(parking));
        }
        return response;
    }

    // GET /api/parkings/{id}; an unknown id ends as 404 through ParkingNotFoundMapper
    @GET
    @Path("/{id}")
    public ParkingResponse getParkingById(@PathParam("id") long id) {
        return ParkingResponse.from(parkingService.getById(id));
    }
}
