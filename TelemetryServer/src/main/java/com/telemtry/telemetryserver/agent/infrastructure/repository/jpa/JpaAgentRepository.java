package com.telemtry.telemetryserver.agent.infrastructure.repository.jpa;

import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import com.telemtry.telemetryserver.agent.domain.repository.AgentRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository("jpaAgentRepository")
public class JpaAgentRepository implements AgentRepository {

    private final AgentJpaRepository repository;

    public JpaAgentRepository(AgentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Agent> findByInstallationId(String installationId) {
        return repository.findAgentByInstallationId(installationId);
    }

    @Override
    public Agent save(Agent agent) {
        return repository.save(agent);
    }

    @Override
    public Optional<Agent> findById(long id) {
        return repository.findById(id);
    }

    @Override
    public List<Agent> findAll() {
        return repository.findAll();
    }

    @Override
    public List<Agent> findAllByStatus(AgentStatus status) {
        return repository.findAgentsByStatus(status);
    }

    @Override
    public void delete(Agent agent) {
        repository.delete(agent);
    }

    @Override
    public void deleteByPublicId(String publicId) {
        repository.deleteByPublicId(publicId);
    }

    @Override
    public List<Agent> findAgentsByUserId(long userId) {
        return repository.findAgentsByUserId(userId);
    }

    @Override
    public Optional<Agent> findBySecureToken(String secureToken) {
        return repository.findAgentBySecureHashToken(secureToken);
    }

    @Override
    public Optional<Agent> findByPublicId(String publicId) {
        return repository.findAgentByPublicId(publicId);
    }
}
