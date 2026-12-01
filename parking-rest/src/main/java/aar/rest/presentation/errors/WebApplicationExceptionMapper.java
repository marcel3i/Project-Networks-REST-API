package aar.rest.presentation.errors;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

// Errors that Jersey itself raises already carry the right status (404 unknown path,
// 405 wrong method, 415 not JSON, 400 from our BadRequestException...).
// We keep that status and only give the body the same JSON shape as our other errors.
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException exception) {
        return ErrorResponses.of(exception.getResponse().getStatus(), exception.getMessage());
    }
}
