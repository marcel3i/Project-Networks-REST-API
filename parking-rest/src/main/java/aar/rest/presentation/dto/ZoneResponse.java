package aar.rest.presentation.dto;

import aar.rest.domain.Zone;

// What a zone looks like in the API's JSON
public record ZoneResponse(String id, String name) {

    public static ZoneResponse from(Zone zone) {
        return new ZoneResponse(zone.id(), zone.name());
    }
}
