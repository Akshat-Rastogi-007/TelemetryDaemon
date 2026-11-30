package com.telemtry.telemetryserver.agent.application;

import com.telemtry.telemetryserver.agent.api.CurrentAgentProvider;
import com.telemtry.telemetryserver.agent.api.response.AgentDesiredConfigResponse;
import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import com.telemtry.telemetryserver.agent.domain.repository.AgentRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AgentConfigurationService {

    private final CurrentAgentProvider currentAgentProvider;
    private final AgentRepository agentRepository;
    private final AgentConfigService agentConfigService;


    public AgentConfigurationService(CurrentAgentProvider currentAgentProvider,
                                     @Qualifier("jpaAgentRepository")
                                     AgentRepository agentRepository,
                                     AgentConfigService agentConfigService) {
        this.currentAgentProvider = currentAgentProvider;
        this.agentRepository = agentRepository;
        this.agentConfigService = agentConfigService;
    }


    /**
     * Records a heartbeat and returns the configuration the agent should be
     * running, so a dashboard change is picked up on the agent's next heartbeat.
     */
    @Transactional
    public AgentDesiredConfigResponse agentHeartbeatCheck() {

        Agent agent = currentAgentProvider.currentAgent();

        LocalDateTime now = LocalDateTime.now();

        agent.setStatus(AgentStatus.ONLINE);
        agent.setLastHeartBeat(now);
        agent.setLastSeenAt(now);

        Agent saved = agentRepository.save(agent);

        return agentConfigService.desiredConfig(saved);
    }
}
