package aar.rest.presentation.errors;

import aar.rest.application.ParkingNotFoundException;
import aar.rest.presentation.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

// The service only says "not found"; turning that into HTTP 404 is the presentation layer's job
@Provider
public class ParkingNotFoundMapper implements ExceptionMapper<ParkingNotFoundException> {

    @Override
    public Response toResponse(ParkingNotFoundException exception) {
        return Response.status(Response.Status.NOT_FOUND)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(exception.getMessage()))
                .build();
    }
}
