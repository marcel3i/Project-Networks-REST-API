package aar.rest.presentation.controllers;

import aar.rest.application.ParkingService;
import aar.rest.domain.Parking;
import aar.rest.infrastructure.composition.CompositionRoot;
import aar.rest.presentation.dto.CreateParkingRequest;
import aar.rest.presentation.dto.ParkingResponse;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.math.BigDecimal;
import java.net.URI;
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

    // POST /api/parkings -> 201 Created, Location header and the new parking.
    // Invalid data ends as 400 through InvalidParkingMapper.
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response createParking(CreateParkingRequest request, @Context UriInfo uriInfo) {
        // Checks on the shape of the request; the business rules are checked by the domain
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        Parking created = parkingService.register(request.name(), request.zone(), toCapacity(request.capacity()));

        // Location tells the client where the new resource lives: .../api/parkings/{id}
        URI location = uriInfo.getAbsolutePathBuilder()
                .path(String.valueOf(created.getId()))
                .build();
        return Response.created(location)
                .entity(ParkingResponse.from(created))
                .build();
    }

    // DELETE /api/parkings/{id} -> 204 No Content, or 404 if it does not exist
    @DELETE
    @Path("/{id}")
    public Response deleteParking(@PathParam("id") long id) {
        parkingService.delete(id);
        return Response.noContent().build();
    }

    // JSON has only "numbers", so 12.5 or 1e20 must be rejected here, before they reach the int of the domain.
    // Whether the number is positive is a business rule, checked by Parking.
    private static int toCapacity(BigDecimal capacity) {
        if (capacity == null) {
            throw new BadRequestException("Capacity is required");
        }
        try {
            return capacity.intValueExact();
        } catch (ArithmeticException e) {
            throw new BadRequestException("Capacity must be a whole number, got: " + capacity);
        }
    }
}
