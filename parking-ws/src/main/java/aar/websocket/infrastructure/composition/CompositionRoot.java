package aar.websocket.infrastructure.composition;

import aar.websocket.application.TrackingService;
import aar.websocket.domain.ParkingCatalogClient;
import aar.websocket.domain.TrackingPanelRepository;
import aar.websocket.infrastructure.config.AppConfig;
import aar.websocket.infrastructure.persistence.InMemoryTrackingPanelRepository;
import aar.websocket.infrastructure.rest.RestParkingCatalogClient;
import aar.websocket.infrastructure.scheduling.CatalogPoller;
import aar.websocket.presentation.WebSocketZoneNotifier;

import java.time.Duration;

// The single place where the application is assembled: it creates the objects,
// connects their dependencies and chooses the concrete implementations.
public final class CompositionRoot {

    private static final AppConfig config = AppConfig.load("parking-ws.properties");

    private static final ParkingCatalogClient catalogClient = new RestParkingCatalogClient(
            config.getRequired("rest.base-url"),
            config.getRequired("rest.token"),
            Duration.ofSeconds(config.getPositiveInt("rest.timeout.seconds")));

    private static final TrackingPanelRepository panelRepository = new InMemoryTrackingPanelRepository();
    private static final WebSocketZoneNotifier notifier = new WebSocketZoneNotifier();
    private static final TrackingService trackingService =
            new TrackingService(catalogClient, panelRepository, notifier);

    private static final CatalogPoller catalogPoller = new CatalogPoller(
            trackingService, Duration.ofSeconds(config.getPositiveInt("polling.interval.seconds")));

    private CompositionRoot() {
    }

    public static TrackingService getTrackingService() {
        return trackingService;
    }

    public static WebSocketZoneNotifier getNotifier() {
        return notifier;
    }

    public static CatalogPoller getCatalogPoller() {
        return catalogPoller;
    }
}
