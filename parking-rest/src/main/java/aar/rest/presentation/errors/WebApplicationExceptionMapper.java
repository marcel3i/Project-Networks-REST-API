package aar.rest.presentation.errors;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

// Errors that Jersey itself raises already carry the right status (404 unknown path,
// 405 wrong method, 415 not JSON, 400 from the controller's BadRequestException...).
// That status is kept; only the body gets the same JSON shape as the other errors.
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException exception) {
        return ErrorResponses.of(exception.getResponse().getStatus(), exception.getMessage());
    }
}
