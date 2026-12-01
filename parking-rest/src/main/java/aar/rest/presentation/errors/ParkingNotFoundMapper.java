package aar.rest.presentation.errors;

import aar.rest.application.ParkingNotFoundException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

// The service only says "not found"; turning that into HTTP 404 is the presentation layer's job
@Provider
public class ParkingNotFoundMapper implements ExceptionMapper<ParkingNotFoundException> {

    @Override
    public Response toResponse(ParkingNotFoundException exception) {
        return ErrorResponses.of(Response.Status.NOT_FOUND.getStatusCode(), exception.getMessage());
    }
}
