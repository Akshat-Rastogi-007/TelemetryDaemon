package agent.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Parses the heartbeat response body into a RemoteAgentConfig.
 * Returns null when the body does not contain a usable config, so the agent
 * simply keeps its current settings.
 */
public class AgentConfigParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public RemoteAgentConfig parse(String body) {

        if (body == null || body.isBlank()) {
            return null;
        }

        try {

            JsonNode root = objectMapper.readTree(body);
            JsonNode data = root.has("data") ? root.get("data") : root;

            if (data == null || !data.isObject()) {
                return null;
            }

            RemoteAgentConfig config = new RemoteAgentConfig();
            config.setVersion(data.path("version").asLong(0));
            config.setHeartbeatIntervalSeconds(data.path("heartbeatIntervalSeconds").asInt(0));

            JsonNode collectors = data.get("collectors");

            if (collectors != null && collectors.isArray()) {
                for (JsonNode node : collectors) {

                    String id = node.path("collectorId").asText(null);

                    if (id == null || id.isBlank()) {
                        continue;
                    }

                    config.getCollectors().put(id, new RemoteAgentConfig.CollectorConfig(
                            id,
                            node.path("enabled").asBoolean(true),
                            node.path("intervalSeconds").asInt(0)
                    ));
                }
            }

            return config;

        } catch (Exception e) {
            return null;
        }
    }
}
