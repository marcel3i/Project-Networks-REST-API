package aar.rest.presentation.errors;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.logging.Level;
import java.util.logging.Logger;

// Last resort for anything no other mapper handles. Jersey picks the most specific mapper,
// so this one only runs for real bugs. The details go to the server log, not to the client.
@Provider
public class UnexpectedErrorMapper implements ExceptionMapper<Exception> {

    private static final Logger LOGGER = Logger.getLogger(UnexpectedErrorMapper.class.getName());

    @Override
    public Response toResponse(Exception exception) {
        LOGGER.log(Level.SEVERE, "Unexpected error while handling a request", exception);
        return ErrorResponses.of(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), "Internal server error");
    }
}
