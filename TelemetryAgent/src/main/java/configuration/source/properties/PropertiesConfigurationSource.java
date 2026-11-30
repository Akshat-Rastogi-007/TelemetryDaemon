package configuration.source.properties;

import configuration.AgentConfig;
import configuration.source.ConfigurationSource;
import exceptions.ConfigurationLoadException;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

public class PropertiesConfigurationSource implements ConfigurationSource {

    private static final String CONFIG_PATH_ENV = "TELEMETRY_CONFIG";
    private static final Path DEFAULT_PATH = Path.of("config/config.properties");

    @Override
    public void load(AgentConfig config) {

        Path path = resolvePath();

        if (!Files.exists(path)) {
            // No properties file is fine: defaults + arguments are enough to run.
            return;
        }

        Properties properties = new Properties();

        try (BufferedReader reader = Files.newBufferedReader(path)) {

            properties.load(reader);

            config.setServerUrl(properties.getProperty("server.url"));
            config.setAgentId(properties.getProperty("agent.id"));

            String heartbeat = properties.getProperty("heartbeat.interval");
            if (heartbeat != null && !heartbeat.isBlank()) {
                config.setHeartbeatDuration(Duration.ofSeconds(Long.parseLong(heartbeat.trim())));
            }

            String metric = properties.getProperty("metric.interval");
            if (metric != null && !metric.isBlank()) {
                config.setMetricDuration(Duration.ofSeconds(Long.parseLong(metric.trim())));
            }

            String transportType = properties.getProperty("transport.type");
            if (transportType != null && !transportType.isBlank()) {
                config.setTransportType(transportType.trim());
            }

        } catch (IOException e) {
            throw new ConfigurationLoadException("Error loading the configuration due to : " + e.getMessage());
        } catch (NumberFormatException e) {
            throw new ConfigurationLoadException("Invalid numeric value in configuration: " + e.getMessage());
        }
    }

    private static Path resolvePath() {
        String override = System.getenv(CONFIG_PATH_ENV);
        return override != null && !override.isBlank() ? Path.of(override.trim()) : DEFAULT_PATH;
    }
}
