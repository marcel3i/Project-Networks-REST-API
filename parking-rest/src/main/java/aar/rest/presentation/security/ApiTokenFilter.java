package aar.rest.presentation.security;

import aar.rest.infrastructure.composition.CompositionRoot;
import aar.rest.presentation.dto.ErrorResponse;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// Every request to /api must carry the application token: "Authorization: Bearer <token>".
// @PreMatching: the check runs before Jersey looks for the resource, so without a valid token
// the client gets 401 for every path and learns nothing about which paths or methods exist.
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION)
public class ApiTokenFilter implements ContainerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final byte[] EXPECTED_TOKEN = CompositionRoot.getApiToken().getBytes(StandardCharsets.UTF_8);

    @Override
    public void filter(ContainerRequestContext request) {
        String header = request.getHeaderString(HttpHeaders.AUTHORIZATION);
        // The scheme name is case-insensitive in HTTP ("bearer" is also valid)
        if (header == null || !header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            reject(request, "Missing application token");
            return;
        }
        byte[] token = header.substring(BEARER_PREFIX.length()).trim().getBytes(StandardCharsets.UTF_8);
        // isEqual takes the same time wherever the first different character is,
        // so the response time does not help to guess the token
        if (!MessageDigest.isEqual(token, EXPECTED_TOKEN)) {
            reject(request, "Invalid application token");
        }
    }

    // abortWith stops the request here: the controller never runs. Exception mappers are not used
    // for an aborted request, so the response is built here with the same JSON shape as other errors.
    private static void reject(ContainerRequestContext request, String message) {
        request.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(message))
                .build());
    }
}
