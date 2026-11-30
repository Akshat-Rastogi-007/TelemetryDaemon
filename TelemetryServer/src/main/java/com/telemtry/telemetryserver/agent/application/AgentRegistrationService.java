package com.telemtry.telemetryserver.agent.application;

import com.telemtry.telemetryserver.agent.api.request.AgentRequestDto;
import com.telemtry.telemetryserver.agent.api.request.CollectorRequestDto;
import com.telemtry.telemetryserver.agent.api.response.AgentResponseDto;
import com.telemtry.telemetryserver.agent.api.response.CollectorResponseDto;
import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import com.telemtry.telemetryserver.agent.domain.model.Collector;
import com.telemtry.telemetryserver.agent.domain.model.SystemInfo;
import com.telemtry.telemetryserver.agent.domain.repository.AgentRepository;
import com.telemtry.telemetryserver.common.exception.ResourceAlreadyExistsException;
import com.telemtry.telemetryserver.common.infrastructure.hash.Hasher;
import com.telemtry.telemetryserver.common.infrastructure.secureKeyGenerator.SecureKeyGenerator;
import com.telemtry.telemetryserver.user.api.CurrentUserProvider;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AgentRegistrationService {

    public static final String AGENT_TOKEN_PREFIX = "agt_";

    private static final Logger logger = LoggerFactory.getLogger(AgentRegistrationService.class);

    private final AgentRepository agentRepository;
    private final SecureKeyGenerator credentialGenerator;
    private final Hasher credentialHasher;
    private final CurrentUserProvider currentUserProvider;

    @Value("${telemetry.agent.default-heartbeat-seconds:30}")
    private int defaultHeartbeatSeconds;

    @Value("${telemetry.agent.default-collector-interval-seconds:15}")
    private int defaultCollectorIntervalSeconds;

    public AgentRegistrationService(
            @Qualifier("jpaAgentRepository")
            AgentRepository agentRepository,
            SecureKeyGenerator credentialGenerator,
            Hasher credentialHasher,
            @Qualifier("patSecurityCurrentUserProvider")
            CurrentUserProvider currentUserProvider) {
        this.agentRepository = agentRepository;
        this.credentialGenerator = credentialGenerator;
        this.credentialHasher = credentialHasher;
        this.currentUserProvider = currentUserProvider;
    }


    @Transactional
    public AgentResponseDto registerAgent(AgentRequestDto dto) {

        long userId = currentUserProvider.currentUser().getId();

        if (agentRepository.findByInstallationId(dto.getInstallationId()).isPresent()) {
            logger.warn("Agent registration rejected. installationId={} already registered.", dto.getInstallationId());
            throw new ResourceAlreadyExistsException("Agent is already registered");
        }

        Agent agent = mapToAgent(dto, userId);

        agent.setRegisteredAt(LocalDateTime.now());
        agent.setStatus(AgentStatus.OFFLINE);
        agent.setHeartbeatIntervalSeconds(defaultHeartbeatSeconds);
        agent.setConfigVersion(0L);

        String secureKey = AGENT_TOKEN_PREFIX + credentialGenerator.generateSecureKey();
        agent.setSecureHashToken(credentialHasher.getHash(secureKey));

        Agent savedAgent = agentRepository.save(agent);

        logger.info("Agent registered. publicId={} userId={}", savedAgent.getPublicId(), userId);

        return mapToAgentResponseDto(savedAgent, secureKey);
    }


    private Agent mapToAgent(AgentRequestDto dto, long userId) {

        Agent agent = new Agent();

        SystemInfo systemInfo = new SystemInfo(dto.getJavaVersion(), dto.getOperatingSystem(), dto.getArchitecture());
        agent.setDeviceName(dto.getDeviceName());
        agent.setAuthType(dto.getAuthType());
        agent.setVersion(dto.getVersion());
        agent.setSystemInfo(systemInfo);
        agent.setInstallationId(dto.getInstallationId());
        agent.setUserId(userId);

        // The relation is mappedBy="agent", so the owning side must be set here or
        // agent_id is written as NULL and the insert fails.
        agent.setCollectors(getCollectors(dto.getCollectors(), agent));

        return agent;
    }

    private List<Collector> getCollectors(List<CollectorRequestDto> dtoList, Agent agent) {

        List<Collector> collectors = new ArrayList<>();

        if (dtoList == null) {
            return collectors;
        }

        for (CollectorRequestDto dto : dtoList) {

            Collector collector = new Collector();
            collector.setCollectorId(dto.getId());
            collector.setEnabled(dto.isEnabled());
            collector.setIntervalSeconds(defaultCollectorIntervalSeconds);
            collector.setAgent(agent);

            collectors.add(collector);
        }

        return collectors;
    }

    private static AgentResponseDto mapToAgentResponseDto(Agent agent, String secureKey) {

        AgentResponseDto dto = new AgentResponseDto();

        dto.setAgentId(agent.getPublicId());
        dto.setInstallationId(agent.getInstallationId());
        dto.setDeviceName(agent.getDeviceName());
        dto.setStatus(agent.getStatus() == null ? AgentStatus.OFFLINE.name() : agent.getStatus().name());
        dto.setVersion(String.valueOf(agent.getVersion()));
        dto.setRegisteredAt(agent.getRegisteredAt());
        dto.setSecureKey(secureKey);

        SystemInfo systemInfo = agent.getSystemInfo();
        if (systemInfo != null) {
            dto.setOperatingSystem(systemInfo.getOperatingSystem());
            dto.setArchitecture(systemInfo.getArchitecture());
            dto.setJavaVersion(systemInfo.getJavaVersion());
        }

        if (agent.getCollectors() != null) {
            dto.setCollectors(agent.getCollectors().stream()
                    .map(c -> new CollectorResponseDto(c.getCollectorId(), c.isEnabled(), c.getIntervalSeconds()))
                    .toList());
        }

        return dto;
    }
}
