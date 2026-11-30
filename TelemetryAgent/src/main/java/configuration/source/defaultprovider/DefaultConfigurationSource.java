package configuration.source.defaultprovider;

import configuration.AgentConfig;
import configuration.source.ConfigurationSource;

import java.time.Duration;

public class DefaultConfigurationSource implements ConfigurationSource {

    private static final long DEFAULT_HEARTBEAT_SECONDS = 30;
    private static final long DEFAULT_METRIC_SECONDS = 15;

    @Override
    public void load(AgentConfig config) {

        config.setHeartbeatDuration(Duration.ofSeconds(DEFAULT_HEARTBEAT_SECONDS));
        config.setMetricDuration(Duration.ofSeconds(DEFAULT_METRIC_SECONDS));

        if (config.getTransportType() == null) {
            config.setTransportType("http");
        }

        if (config.getVersion() == 0.0f) {
            config.setVersion(1.0f);
        }
    }
}
