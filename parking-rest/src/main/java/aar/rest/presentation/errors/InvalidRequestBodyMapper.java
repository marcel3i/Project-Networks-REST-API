package aar.rest.presentation.errors;

import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

// Jersey wraps a body it cannot turn into the DTO (broken JSON, text where a number is expected)
// in a ProcessingException. That is the client's mistake, so 400 instead of 500.
@Provider
public class InvalidRequestBodyMapper implements ExceptionMapper<ProcessingException> {

    @Override
    public Response toResponse(ProcessingException exception) {
        return ErrorResponses.of(Response.Status.BAD_REQUEST.getStatusCode(),
                "Request body is not valid JSON for this resource");
    }
}
