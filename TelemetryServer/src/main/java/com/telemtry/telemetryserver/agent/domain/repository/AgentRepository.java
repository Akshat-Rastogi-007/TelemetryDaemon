package com.telemtry.telemetryserver.agent.domain.repository;

import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AgentRepository {

    Agent save(Agent agent);

    Optional<Agent> findById(long id);

    List<Agent> findAll();

    List<Agent> findAllByStatus(AgentStatus status);

    Optional<Agent> findByInstallationId(String installationId);

    void delete(Agent agent);

    void deleteByPublicId(String publicId);

    List<Agent> findAgentsByUserId(long userId);

    Optional<Agent> findBySecureToken(String secureToken);

    Optional<Agent> findByPublicId(String publicId);
}
