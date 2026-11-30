package agent.config;

import java.util.HashMap;
import java.util.Map;

/**
 * Desired configuration returned by the server on each heartbeat.
 */
public class RemoteAgentConfig {

    private long version;
    private int heartbeatIntervalSeconds;
    private final Map<String, CollectorConfig> collectors = new HashMap<>();

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    public int getHeartbeatIntervalSeconds() {
        return heartbeatIntervalSeconds;
    }

    public void setHeartbeatIntervalSeconds(int heartbeatIntervalSeconds) {
        this.heartbeatIntervalSeconds = heartbeatIntervalSeconds;
    }

    public Map<String, CollectorConfig> getCollectors() {
        return collectors;
    }

    public static class CollectorConfig {

        private final String collectorId;
        private final boolean enabled;
        private final int intervalSeconds;

        public CollectorConfig(String collectorId, boolean enabled, int intervalSeconds) {
            this.collectorId = collectorId;
            this.enabled = enabled;
            this.intervalSeconds = intervalSeconds;
        }

        public String getCollectorId() {
            return collectorId;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public int getIntervalSeconds() {
            return intervalSeconds;
        }
    }
}
