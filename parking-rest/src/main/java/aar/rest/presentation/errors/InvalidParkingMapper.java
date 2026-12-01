package aar.rest.presentation.errors;

import aar.rest.domain.InvalidParkingException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

// Data that breaks a business rule (blank name, capacity not positive, unknown zone) -> 400
@Provider
public class InvalidParkingMapper implements ExceptionMapper<InvalidParkingException> {

    @Override
    public Response toResponse(InvalidParkingException exception) {
        return ErrorResponses.of(Response.Status.BAD_REQUEST.getStatusCode(), exception.getMessage());
    }
}
