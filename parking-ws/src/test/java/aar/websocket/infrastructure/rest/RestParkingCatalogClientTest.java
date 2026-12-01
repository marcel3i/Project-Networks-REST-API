package aar.websocket.infrastructure.rest;

import aar.websocket.domain.CatalogUnavailableException;
import aar.websocket.domain.Parking;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RestParkingCatalogClientTest {

    @Test
    void readsParkingsInTheFormatOfTheRestService() {
        String json = """
                [{"availableSpaces":57,"capacity":60,"id":3,"lastUpdated":"2026-12-01T17:51:29Z",
                  "name":"Sant Pere i Sant Pau","zone":"NORTH"}]""";

        List<Parking> parkings = RestParkingCatalogClient.parseParkings(json);

        assertEquals(List.of(new Parking(3, "Sant Pere i Sant Pau", "NORTH", 60, 57,
                Instant.parse("2026-12-01T17:51:29Z"))), parkings);
    }

    @Test
    void unusableAnswerCountsAsUnavailableCatalogue() {
        // An error body instead of the list, broken JSON, a missing field: none may crash the poller
        assertThrows(CatalogUnavailableException.class,
                () -> RestParkingCatalogClient.parseParkings("{\"error\":\"Invalid application token\"}"));
        assertThrows(CatalogUnavailableException.class,
                () -> RestParkingCatalogClient.parseParkings("[{\"id\": 1,"));
        assertThrows(CatalogUnavailableException.class,
                () -> RestParkingCatalogClient.parseZones("[{\"id\": \"NORTH\"}]"));
    }
}
