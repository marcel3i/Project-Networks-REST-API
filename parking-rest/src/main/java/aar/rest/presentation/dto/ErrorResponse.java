package aar.rest.presentation.dto;

// Body of every error response, e.g. {"error": "Parking not found with id 42"}
public record ErrorResponse(String error) {
}
