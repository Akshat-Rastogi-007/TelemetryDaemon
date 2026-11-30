package com.telemtry.telemetryserver.agent.application;

import com.telemtry.telemetryserver.agent.api.response.AgentResponseDto;
import com.telemtry.telemetryserver.agent.api.response.CollectorResponseDto;
import com.telemtry.telemetryserver.agent.api.response.InfrastructureSummaryDto;
import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import com.telemtry.telemetryserver.agent.domain.model.Collector;
import com.telemtry.telemetryserver.agent.domain.model.SystemInfo;
import com.telemtry.telemetryserver.agent.domain.repository.AgentRepository;
import com.telemtry.telemetryserver.common.exception.ResourceNotFoundException;
import com.telemtry.telemetryserver.user.api.CurrentUserProvider;
import com.telemtry.telemetryserver.user.domain.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;


@Service
public class AgentService {

    private static final Logger logger = LoggerFactory.getLogger(AgentService.class);

    private final AgentRepository agentRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AgentStatusResolver statusResolver;


    public AgentService(@Qualifier("jpaAgentRepository") AgentRepository agentRepository,
                        @Qualifier("userSecurityCurrentUserProvider") CurrentUserProvider currentUserProvider,
                        AgentStatusResolver statusResolver) {
        this.agentRepository = agentRepository;
        this.currentUserProvider = currentUserProvider;
        this.statusResolver = statusResolver;
    }


    @Transactional(readOnly = true)
    public List<AgentResponseDto> getAllAgents() {

        long userId = currentUserProvider.currentUser().getId();

        return agentRepository.findAgentsByUserId(userId)
                .stream()
                .map(this::mapToAgentResponseDto)
                .toList();
    }


    @Transactional(readOnly = true)
    public InfrastructureSummaryDto getSummary() {

        long userId = currentUserProvider.currentUser().getId();

        List<Agent> agents = agentRepository.findAgentsByUserId(userId);

        long online = agents.stream()
                .filter(a -> statusResolver.effectiveStatus(a) == AgentStatus.ONLINE)
                .count();

        InfrastructureSummaryDto summary = new InfrastructureSummaryDto();
        summary.setTotalAgents(agents.size());
        summary.setOnlineAgents(online);
        summary.setOfflineAgents(agents.size() - online);

        return summary;
    }


    public Optional<Agent> findBySecureToken(String secureToken) {
        return agentRepository.findBySecureToken(secureToken);
    }


    @Transactional(readOnly = true)
    public AgentResponseDto findByPublicId(String publicId) {
        return mapToAgentResponseDto(requireOwnedAgent(publicId));
    }


    @Transactional
    public void deleteAgent(String publicId) {

        Agent agent = requireOwnedAgent(publicId);

        logger.info("Deleting agent publicId={} for owner userId={}", publicId, agent.getUserId());

        agentRepository.delete(agent);
    }


    /**
     * Resolves an agent by public id and rejects it unless it belongs to the
     * authenticated user. This is the single authorization gate for agent access.
     * Returns the internal id so other modules (telemetry) can scope their queries
     * without reaching into the agent domain themselves.
     */
    public long requireOwnedAgentId(String publicId) {
        return requireOwnedAgent(publicId).getId();
    }


    public Agent requireOwnedAgent(String publicId) {

        User user = currentUserProvider.currentUser();

        Agent agent = agentRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + publicId));

        if (agent.getUserId() != user.getId()) {
            logger.warn("Cross-tenant access blocked. userId={} attempted agent publicId={}",
                    user.getId(), publicId);
            throw new ResourceNotFoundException("Agent not found: " + publicId);
        }

        return agent;
    }


    private AgentResponseDto mapToAgentResponseDto(Agent agent) {

        AgentResponseDto dto = new AgentResponseDto();

        dto.setAgentId(agent.getPublicId());
        dto.setDeviceName(agent.getDeviceName());
        dto.setStatus(statusResolver.effectiveStatus(agent).name());
        dto.setVersion(String.valueOf(agent.getVersion()));
        dto.setRegisteredAt(agent.getRegisteredAt());
        dto.setLastHeartBeat(agent.getLastHeartBeat());
        dto.setLastSeenAt(agent.getLastSeenAt());
        dto.setInstallationId(agent.getInstallationId());
        dto.setHeartbeatIntervalSeconds(agent.getHeartbeatIntervalSeconds());
        dto.setConfigVersion(agent.getConfigVersion());
        dto.setSecureKey("");

        SystemInfo systemInfo = agent.getSystemInfo();

        if (systemInfo != null) {
            dto.setOperatingSystem(systemInfo.getOperatingSystem());
            dto.setArchitecture(systemInfo.getArchitecture());
            dto.setJavaVersion(systemInfo.getJavaVersion());
        }

        dto.setCollectors(agent.getCollectors() == null
                ? List.of()
                : agent.getCollectors().stream().map(this::toCollectorDto).toList());

        return dto;
    }

    private CollectorResponseDto toCollectorDto(Collector collector) {
        return new CollectorResponseDto(
                collector.getCollectorId(),
                collector.isEnabled(),
                collector.getIntervalSeconds()
        );
    }
}
