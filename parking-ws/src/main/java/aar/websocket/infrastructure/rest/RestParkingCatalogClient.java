package aar.websocket.infrastructure.rest;

import aar.websocket.domain.CatalogUnavailableException;
import aar.websocket.domain.Parking;
import aar.websocket.domain.ParkingCatalogClient;
import aar.websocket.domain.Zone;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Reads the catalogue from the REST service over HTTP. Only this class knows the URLs, the token
// and the JSON format of the REST API; the rest of the application sees ParkingCatalogClient.
public final class RestParkingCatalogClient implements ParkingCatalogClient {

    private final HttpClient httpClient;
    private final URI zonesUri;
    private final URI parkingsUri;
    private final String token;
    private final Duration timeout;

    public RestParkingCatalogClient(String baseUrl, String token, Duration timeout) {
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        this.zonesUri = URI.create(base + "zones");
        this.parkingsUri = URI.create(base + "parkings");
        this.token = token;
        this.timeout = timeout;
        // One client for the whole application: it reuses connections between polls
        this.httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    @Override
    public List<Zone> fetchZones() {
        return parseZones(get(zonesUri));
    }

    @Override
    public List<Parking> fetchParkings() {
        return parseParkings(get(parkingsUri));
    }

    private String get(URI uri) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(timeout) // a REST service that hangs must not block the poller forever
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                // e.g. 401 when the token in the configuration does not match the REST service
                throw new CatalogUnavailableException(uri + " answered HTTP " + response.statusCode());
            }
            return response.body();
        } catch (IOException e) {
            throw new CatalogUnavailableException("Cannot reach " + uri + ": " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // the application is stopping; keep the signal
            throw new CatalogUnavailableException("Request to " + uri + " was interrupted", e);
        }
    }

    // Parsing is package-private and static so it can be unit-tested without a server
    static List<Zone> parseZones(String json) {
        try (JsonReader reader = Json.createReader(new StringReader(json))) {
            List<Zone> zones = new ArrayList<>();
            for (JsonValue value : reader.readArray()) {
                JsonObject zone = value.asJsonObject();
                zones.add(new Zone(zone.getString("id"), zone.getString("name")));
            }
            return zones;
        } catch (RuntimeException e) {
            // Not JSON, not an array, a missing field, a wrong type...: the answer cannot be used
            throw new CatalogUnavailableException("Unexpected zones answer from the REST service", e);
        }
    }

    static List<Parking> parseParkings(String json) {
        try (JsonReader reader = Json.createReader(new StringReader(json))) {
            List<Parking> parkings = new ArrayList<>();
            for (JsonValue value : reader.readArray()) {
                JsonObject parking = value.asJsonObject();
                parkings.add(new Parking(
                        parking.getJsonNumber("id").longValueExact(),
                        parking.getString("name"),
                        parking.getString("zone"),
                        parking.getInt("capacity"),
                        parking.getInt("availableSpaces"),
                        Instant.parse(parking.getString("lastUpdated"))));
            }
            return parkings;
        } catch (RuntimeException e) {
            throw new CatalogUnavailableException("Unexpected parkings answer from the REST service", e);
        }
    }
}
