package aar.rest.infrastructure.scheduling;

import aar.rest.application.AvailabilitySimulator;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

// Runs the availability simulation on its own background thread, once every period.
// Started and stopped by AppLifecycleListener together with the web application.
public final class AvailabilityScheduler {

    private static final Logger LOGGER = Logger.getLogger(AvailabilityScheduler.class.getName());

    private final AvailabilitySimulator simulator;
    private final Duration period;
    private ScheduledExecutorService executor;

    public AvailabilityScheduler(AvailabilitySimulator simulator, Duration period) {
        this.simulator = simulator;
        this.period = period;
    }

    public synchronized void start() {
        if (executor != null) {
            return; // already running
        }
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "availability-simulator"); // a readable name in logs and thread dumps
            thread.setDaemon(true);
            return thread;
        });
        long millis = period.toMillis();
        executor.scheduleAtFixedRate(this::runCycleSafely, millis, millis, TimeUnit.MILLISECONDS);
        LOGGER.info("Availability simulation started, every " + period.toSeconds() + " s");
    }

    public synchronized void stop() {
        if (executor == null) {
            return;
        }
        executor.shutdownNow(); // no new cycles; interrupts a cycle in progress
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                LOGGER.warning("Availability simulation did not stop in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        executor = null;
        LOGGER.info("Availability simulation stopped");
    }

    // If an exception escaped a scheduled task, the executor would silently cancel all later runs.
    // So one failed cycle is logged and the next one runs as planned.
    private void runCycleSafely() {
        try {
            simulator.runCycle();
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Availability simulation cycle failed", e);
        }
    }
}
