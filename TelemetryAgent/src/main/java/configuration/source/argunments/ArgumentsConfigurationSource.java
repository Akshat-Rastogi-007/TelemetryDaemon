package configuration.source.argunments;

import configuration.AgentConfig;
import configuration.source.ConfigurationSource;

import java.time.Duration;

public class ArgumentsConfigurationSource implements ConfigurationSource {

    private final String[] args;

    public ArgumentsConfigurationSource(String[] args) {
        this.args = args;
    }

    @Override
    public void load(AgentConfig config) {

        for (String arg : args) {

            if (arg.startsWith("--server=")) {
                config.setServerUrl(extractValue(arg));
            }
            else if (arg.startsWith("--heartbeat=")) {
                config.setHeartbeatDuration(Duration.ofSeconds(Long.parseLong(extractValue(arg))));
            }
            else if (arg.startsWith("--metric=")) {
                config.setMetricDuration(Duration.ofSeconds(Long.parseLong(extractValue(arg))));
            }
            else if (arg.startsWith("--device-name=")) {
                config.setAgentId(extractValue(arg));
            }

        }

    }

    private static String extractValue(String arg) {
        return arg.split("=", 2)[1];
    }
}
