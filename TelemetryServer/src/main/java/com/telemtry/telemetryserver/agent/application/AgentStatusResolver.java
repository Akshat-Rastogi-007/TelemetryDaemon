package com.telemtry.telemetryserver.agent.application;

import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Decides whether an agent is really online right now.
 *
 * The persisted status only changes when the scheduler runs, so a read could
 * otherwise report ONLINE for a machine that stopped a minute ago. Deriving the
 * status at read time makes the dashboard accurate immediately, while the
 * scheduler still persists the change for consistency.
 *
 * The window scales with the agent's own heartbeat interval (three missed beats),
 * so agents configured to heartbeat faster also go offline sooner.
 */
@Component
public class AgentStatusResolver {

    private final long minThresholdSeconds;
    private final long maxThresholdSeconds;

    public AgentStatusResolver(
            @Value("${telemetry.agent.offline-threshold-seconds:45}") long minThresholdSeconds,
            @Value("${telemetry.agent.offline-max-threshold-seconds:180}") long maxThresholdSeconds) {
        this.minThresholdSeconds = minThresholdSeconds;
        this.maxThresholdSeconds = maxThresholdSeconds;
    }

    /** How long without a heartbeat before this agent is considered offline. */
    public Duration offlineThreshold(Agent agent) {

        Long heartbeat = agent.getHeartbeatIntervalSeconds() == null
                ? null
                : agent.getHeartbeatIntervalSeconds().longValue();

        long base = heartbeat == null ? minThresholdSeconds : heartbeat * 3;

        long effective = Math.min(maxThresholdSeconds, Math.max(minThresholdSeconds, base));

        return Duration.ofSeconds(effective);
    }

    public AgentStatus effectiveStatus(Agent agent, LocalDateTime now) {

        if (agent.getStatus() == AgentStatus.DISABLED) {
            return AgentStatus.DISABLED;
        }

        LocalDateTime lastSignal = agent.getLastHeartBeat() != null
                ? agent.getLastHeartBeat()
                : agent.getLastSeenAt();

        if (lastSignal == null) {
            return AgentStatus.OFFLINE;
        }

        if (lastSignal.plus(offlineThreshold(agent)).isBefore(now)) {
            return AgentStatus.OFFLINE;
        }

        return AgentStatus.ONLINE;
    }

    public AgentStatus effectiveStatus(Agent agent) {
        return effectiveStatus(agent, LocalDateTime.now());
    }
}
