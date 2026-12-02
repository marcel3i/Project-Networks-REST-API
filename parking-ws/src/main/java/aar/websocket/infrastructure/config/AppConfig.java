package aar.websocket.infrastructure.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.logging.Logger;

// Settings of the application, read in two layers (same approach as parking-rest):
//  1. application.properties inside the WAR: defaults that work on a single machine,
//  2. <tomcat>/conf/<overrideFileName>, if it exists: values for a concrete machine.
// The second file wins. It lives outside the WAR, so the lab machines need no rebuild
// and a redeploy does not delete it.
public final class AppConfig {

    private static final Logger LOGGER = Logger.getLogger(AppConfig.class.getName());
    private static final String DEFAULTS_RESOURCE = "/application.properties";

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static AppConfig load(String overrideFileName) {
        Properties properties = new Properties();
        readDefaults(properties);
        readOverrides(properties, overrideFileName);
        return new AppConfig(properties);
    }

    // A missing value is a deployment mistake, so the application stops instead of guessing a default
    public String getRequired(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing configuration value: " + key);
        }
        return value.trim();
    }

    public int getPositiveInt(String key) {
        String value = getRequired(key);
        try {
            int number = Integer.parseInt(value);
            if (number > 0) {
                return number;
            }
        } catch (NumberFormatException e) {
            // reported below with the same message
        }
        throw new IllegalStateException("Configuration value " + key + " must be a positive whole number, got: " + value);
    }

    private static void readDefaults(Properties properties) {
        try (InputStream input = AppConfig.class.getResourceAsStream(DEFAULTS_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException(DEFAULTS_RESOURCE + " is missing from the application");
            }
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + DEFAULTS_RESOURCE, e);
        }
    }

    private static void readOverrides(Properties properties, String overrideFileName) {
        // Tomcat sets catalina.base to its instance folder; outside Tomcat (unit tests) there is no override
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase == null) {
            return;
        }
        Path file = Path.of(catalinaBase, "conf", overrideFileName);
        if (!Files.isRegularFile(file)) {
            LOGGER.info("No " + file + " found, using the defaults from the WAR");
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
            LOGGER.info("Configuration overridden by " + file); // never log the values: they include the token
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }
}
