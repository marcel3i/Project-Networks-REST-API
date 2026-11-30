package aar.rest.presentation.controllers;

import aar.rest.application.ZoneService;
import aar.rest.domain.Zone;
import aar.rest.infrastructure.composition.CompositionRoot;
import aar.rest.presentation.dto.ZoneResponse;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.ArrayList;
import java.util.List;

// Zones are predefined, so they can only be read
@Path("/zones")
@Produces(MediaType.APPLICATION_JSON)
public class ZoneController {

    private static final ZoneService zoneService = CompositionRoot.getZoneService();

    // GET /api/zones
    @GET
    public List<ZoneResponse> getAllZones() {
        List<ZoneResponse> response = new ArrayList<>();
        for (Zone zone : zoneService.getAll()) {
            response.add(ZoneResponse.from(zone));
        }
        return response;
    }
}
