package aar.rest.presentation.errors;

import aar.rest.presentation.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

// Every mapper builds its response here, so all errors of the API have the same JSON shape
final class ErrorResponses {

    private ErrorResponses() {
    }

    static Response of(int status, String message) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(message))
                .build();
    }
}
