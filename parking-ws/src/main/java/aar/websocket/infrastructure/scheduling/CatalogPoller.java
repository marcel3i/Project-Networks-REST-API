package aar.websocket.infrastructure.scheduling;

import aar.websocket.application.TrackingService;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

// Polls the REST catalogue on one background thread. There is a single poller for the whole
// application, so the number of requests to the REST service does not depend on how many users
// are connected. Browsers never poll: they receive the changes through their WebSocket.
public final class CatalogPoller {

    private static final Logger LOGGER = Logger.getLogger(CatalogPoller.class.getName());

    private final TrackingService trackingService;
    private final Duration interval;
    private ScheduledExecutorService executor;

    public CatalogPoller(TrackingService trackingService, Duration interval) {
        this.trackingService = trackingService;
        this.interval = interval;
    }

    public synchronized void start() {
        if (executor != null) {
            return; // already running
        }
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "catalog-poller");
            thread.setDaemon(true);
            return thread;
        });
        // First poll right away, so the first users already see data. Fixed delay (not fixed rate):
        // the next poll waits for the previous HTTP call to finish, so slow answers never pile up.
        executor.scheduleWithFixedDelay(this::pollSafely, 0, interval.toMillis(), TimeUnit.MILLISECONDS);
        LOGGER.info("Catalogue polling started, every " + interval.toSeconds() + " s");
    }

    public synchronized void stop() {
        if (executor == null) {
            return;
        }
        executor.shutdownNow(); // no new polls; interrupts an HTTP call in progress
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                LOGGER.warning("Catalogue polling did not stop in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        executor = null;
        LOGGER.info("Catalogue polling stopped");
    }

    // An exception escaping a scheduled task would silently cancel all later polls
    private void pollSafely() {
        try {
            trackingService.refreshCatalog();
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Catalogue poll failed", e);
        }
    }
}
