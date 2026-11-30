package com.telemtry.telemetryserver.agent.application;

import com.telemtry.telemetryserver.agent.api.request.AgentConfigUpdateRequest;
import com.telemtry.telemetryserver.agent.api.request.CollectorConfigRequest;
import com.telemtry.telemetryserver.agent.api.response.AgentDesiredConfigResponse;
import com.telemtry.telemetryserver.agent.api.response.CollectorConfigResponse;
import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.Collector;
import com.telemtry.telemetryserver.agent.domain.repository.AgentRepository;
import com.telemtry.telemetryserver.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns the remotely managed part of agent configuration: heartbeat cadence and
 * per-collector enable/interval. The agent pulls this on each heartbeat and
 * applies it in place, so no restart is needed.
 */
@Service
public class AgentConfigService {

    private static final Logger logger = LoggerFactory.getLogger(AgentConfigService.class);

    private final AgentRepository agentRepository;
    private final AgentService agentService;

    @Value("${telemetry.agent.default-heartbeat-seconds:30}")
    private int defaultHeartbeatSeconds;

    @Value("${telemetry.agent.default-collector-interval-seconds:15}")
    private int defaultCollectorIntervalSeconds;

    public AgentConfigService(@Qualifier("jpaAgentRepository") AgentRepository agentRepository,
                              AgentService agentService) {
        this.agentRepository = agentRepository;
        this.agentService = agentService;
    }

    /** Effective config for an agent, filling in defaults for anything unset. */
    public AgentDesiredConfigResponse desiredConfig(Agent agent) {

        int heartbeat = agent.getHeartbeatIntervalSeconds() == null
                ? defaultHeartbeatSeconds
                : agent.getHeartbeatIntervalSeconds();

        List<CollectorConfigResponse> collectors = new ArrayList<>();

        for (Collector collector : agent.getCollectors()) {

            int interval = collector.getIntervalSeconds() <= 0
                    ? defaultCollectorIntervalSeconds
                    : collector.getIntervalSeconds();

            collectors.add(new CollectorConfigResponse(
                    collector.getCollectorId(),
                    collector.isEnabled(),
                    interval
            ));
        }

        return new AgentDesiredConfigResponse(agent.getConfigVersion(), heartbeat, collectors);
    }

    /** Convenience for the agent-facing heartbeat, which already has the agent. */
    public AgentDesiredConfigResponse desiredConfigForCurrentAgent(Agent agent) {
        return desiredConfig(agent);
    }

    @Transactional
    public AgentDesiredConfigResponse update(String publicId, AgentConfigUpdateRequest request) {

        Agent agent = agentService.requireOwnedAgent(publicId);

        if (request.getHeartbeatIntervalSeconds() != null) {
            agent.setHeartbeatIntervalSeconds(request.getHeartbeatIntervalSeconds());
        }

        for (CollectorConfigRequest update : request.getCollectors()) {

            Collector collector = agent.getCollectors().stream()
                    .filter(c -> c.getCollectorId().equals(update.getCollectorId()))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Unknown collector '" + update.getCollectorId() + "' for agent " + publicId));

            if (update.getEnabled() != null) {
                collector.setEnabled(update.getEnabled());
            }

            if (update.getIntervalSeconds() != null) {
                collector.setIntervalSeconds(update.getIntervalSeconds());
            }
        }

        // Bump the version so the agent knows to re-apply on its next heartbeat.
        agent.setConfigVersion(agent.getConfigVersion() + 1);

        Agent saved = agentRepository.save(agent);

        logger.info("Updated config for agent publicId={} version={}", publicId, saved.getConfigVersion());

        return desiredConfig(saved);
    }
}
