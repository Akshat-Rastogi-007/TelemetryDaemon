package agent.heartbeat.service;

import agent.config.AgentConfigApplier;
import agent.config.AgentConfigParser;
import agent.config.RemoteAgentConfig;
import agent.connection.ConnectionStateManager;
import agent.heartbeat.schedulars.HeartbeatSchedular;
import agent.heartbeat.transport.HeartbeatTransport;

import java.time.Duration;

public class DefaultHeartbeatService implements HeartbeatService{

    private final HeartbeatSchedular heartbeatSchedular;
    private final HeartbeatTransport heartbeatTransport;
    private final Duration heartBeatInterval;
    private final ConnectionStateManager connectionStateManager;
    private final AgentConfigParser configParser;
    private final AgentConfigApplier configApplier;

    /** Last remote version applied, so unchanged configs are not re-applied. */
    private long lastAppliedVersion = -1;

    public DefaultHeartbeatService(HeartbeatSchedular heartbeatSchedular,
                                   HeartbeatTransport heartbeatTransport,
                                   Duration heartBeatInterval,
                                   ConnectionStateManager connectionStateManager,
                                   AgentConfigParser configParser,
                                   AgentConfigApplier configApplier) {
        this.heartbeatSchedular = heartbeatSchedular;
        this.heartbeatTransport = heartbeatTransport;
        this.heartBeatInterval = heartBeatInterval;
        this.connectionStateManager = connectionStateManager;
        this.configParser = configParser;
        this.configApplier = configApplier;
    }


    @Override
    public void start() {

        heartbeatSchedular.schedule(this::tick, heartBeatInterval);
    }


    private void tick() {

        try {

            String body = heartbeatTransport.sendHeartbeat();

            connectionStateManager.markConnected();

            applyRemoteConfig(body);

        } catch (Exception e) {

            connectionStateManager.markDisconnected();
        }
    }


    /**
     * Applies the config carried by the heartbeat response. Changes are applied
     * once per version bump so repeated identical payloads cost nothing.
     */
    private void applyRemoteConfig(String body) {

        RemoteAgentConfig config = configParser.parse(body);

        if (config == null || config.getVersion() <= lastAppliedVersion) {
            return;
        }

        lastAppliedVersion = config.getVersion();

        if (config.getHeartbeatIntervalSeconds() > 0) {
            heartbeatSchedular.reschedule(Duration.ofSeconds(config.getHeartbeatIntervalSeconds()));
        }

        if (!config.getCollectors().isEmpty()) {
            configApplier.apply(config);
            System.out.println("Applied remote configuration version " + config.getVersion());
        }
    }


    @Override
    public void stop() {

        heartbeatSchedular.stop();
        connectionStateManager.markDisconnected();
    }
}
