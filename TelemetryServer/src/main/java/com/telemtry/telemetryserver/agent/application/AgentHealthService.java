package com.telemtry.telemetryserver.agent.application;

import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import com.telemtry.telemetryserver.agent.domain.repository.AgentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Persists the online-to-offline transition. Reads already derive the status in
 * real time (see AgentStatusResolver); this keeps the stored value in step so
 * other consumers and dashboards that read the column directly stay accurate.
 */
@Service
public class AgentHealthService {

    private static final Logger logger = LoggerFactory.getLogger(AgentHealthService.class);

    private final AgentRepository agentRepository;
    private final AgentStatusResolver statusResolver;

    @Value("${telemetry.agent.offline-threshold-seconds:45}")
    private long offlineThresholdSeconds;

    public AgentHealthService(@Qualifier("jpaAgentRepository") AgentRepository agentRepository,
                              AgentStatusResolver statusResolver) {
        this.agentRepository = agentRepository;
        this.statusResolver = statusResolver;
    }

    @Scheduled(fixedDelayString = "${telemetry.agent.health-check-ms:15000}")
    @Transactional
    public void markStaleAgentsOffline() {

        LocalDateTime now = LocalDateTime.now();

        List<Agent> onlineAgents = agentRepository.findAllByStatus(AgentStatus.ONLINE);

        int changed = 0;

        for (Agent agent : onlineAgents) {

            if (statusResolver.effectiveStatus(agent, now) == AgentStatus.OFFLINE) {
                agent.setStatus(AgentStatus.OFFLINE);
                agentRepository.save(agent);
                changed++;
            }
        }

        if (changed > 0) {
            logger.info("Marked {} agent(s) OFFLINE after missing heartbeats.", changed);
        }
    }
}
