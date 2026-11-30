package aar.rest.domain;

// A predefined area of the city. Zones are fixed: the API can only read them.
public record Zone(String id, String name) {
}
