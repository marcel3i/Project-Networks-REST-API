package aar.rest.infrastructure.composition;

import aar.rest.application.AvailabilitySimulator;
import aar.rest.application.ParkingService;
import aar.rest.application.ZoneService;
import aar.rest.domain.ParkingRepository;
import aar.rest.domain.Zone;
import aar.rest.domain.ZoneRepository;
import aar.rest.infrastructure.config.AppConfig;
import aar.rest.infrastructure.persistence.InMemoryParkingRepository;
import aar.rest.infrastructure.persistence.InMemoryZoneRepository;
import aar.rest.infrastructure.scheduling.AvailabilityScheduler;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Random;

// The single place where the application is assembled: it creates the objects,
// connects their dependencies and chooses the concrete implementations.
public final class CompositionRoot {

    private static final List<Zone> PREDEFINED_ZONES = List.of(
            new Zone("NORTH", "North"),
            new Zone("CENTER", "City Centre"),
            new Zone("SOUTH", "South"));

    private static final AppConfig config = AppConfig.load("parking-rest.properties");
    private static final String apiToken = config.getRequired("api.token");

    // Ticks in whole seconds, so timestamps in the JSON stay short: 2026-12-01T10:00:05Z
    private static final Clock clock = Clock.tickSeconds(ZoneOffset.UTC);

    private static final ZoneRepository zoneRepository = new InMemoryZoneRepository(PREDEFINED_ZONES);
    private static final ParkingRepository parkingRepository = new InMemoryParkingRepository();

    private static final ZoneService zoneService = new ZoneService(zoneRepository);
    private static final ParkingService parkingService =
            new ParkingService(parkingRepository, zoneRepository, clock);

    // The assignment fixes the period: availability changes every 5 seconds
    private static final Duration SIMULATION_PERIOD = Duration.ofSeconds(5);
    private static final AvailabilityScheduler availabilityScheduler = new AvailabilityScheduler(
            new AvailabilitySimulator(parkingRepository, clock, new Random()), SIMULATION_PERIOD);

    static {
        initializeData();
    }

    private CompositionRoot() {
    }

    // The assignment asks for at least two zones with three parkings each for testing
    private static void initializeData() {
        parkingService.register("Campus Sescelades", "NORTH", 120);
        parkingService.register("Hospital Joan XXIII", "NORTH", 200);
        parkingService.register("Sant Pere i Sant Pau", "NORTH", 60);

        parkingService.register("Rambla Nova", "CENTER", 150);
        parkingService.register("Mercat Central", "CENTER", 80);
        parkingService.register("Plaça Imperial Tàrraco", "CENTER", 100);

        parkingService.register("Estació de Tren", "SOUTH", 90);
        parkingService.register("Port", "SOUTH", 250);
        parkingService.register("Serrallo", "SOUTH", 40);
    }

    public static ZoneService getZoneService() {
        return zoneService;
    }

    public static ParkingService getParkingService() {
        return parkingService;
    }

    public static String getApiToken() {
        return apiToken;
    }

    public static AvailabilityScheduler getAvailabilityScheduler() {
        return availabilityScheduler;
    }
}
