package com.telemtry.telemetryserver;

import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import com.telemtry.telemetryserver.agent.domain.model.SystemInfo;
import com.telemtry.telemetryserver.agent.domain.repository.AgentRepository;
import com.telemtry.telemetryserver.telemetry.api.request.MetricRequest;
import com.telemtry.telemetryserver.telemetry.api.request.TelemetryBatchRequest;
import com.telemtry.telemetryserver.telemetry.domain.model.MetricUnit;
import com.telemtry.telemetryserver.telemetry.domain.repository.TelemetryBatchRepository;
import com.telemtry.telemetryserver.user.domain.model.Roles;
import com.telemtry.telemetryserver.user.domain.model.User;
import com.telemtry.telemetryserver.user.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the persistence wiring end to end: agent registration rows, telemetry
 * batches per collector, and the repository queries the dashboard depends on.
 */
@SpringBootTest
@ActiveProfiles("test")
class TelemetryPersistenceTests {

    @Autowired
    @Qualifier("jpaAgentRepository")
    private AgentRepository agentRepository;

    @Autowired
    private TelemetryBatchRepository telemetryBatchRepository;

    @Autowired
    @Qualifier("jpaUserRepository")
    private UserRepository userRepository;

    @Test
    void persistsTelemetryPerCollectorAndQueriesLatest() {

        User user = new User();
        user.setFirstName("Test");
        user.setLastName("User");
        user.setEmail("persistence-" + System.nanoTime() + "@test.local");
        user.setPasswordHash("x");
        user.getRoles().add(Roles.ROLE_USER);
        User savedUser = userRepository.save(user);

        Agent agent = new Agent();
        agent.setPublicId("ag_test_" + System.nanoTime());
        agent.setDeviceName("test-host");
        agent.setInstallationId("install-" + System.nanoTime());
        agent.setStatus(AgentStatus.ONLINE);
        agent.setUserId(savedUser.getId());
        agent.setSystemInfo(new SystemInfo("21", "Linux", "amd64"));
        agent.setRegisteredAt(LocalDateTime.now());
        Agent savedAgent = agentRepository.save(agent);

        saveBatch(savedAgent.getId(), "cpu", "cpu.usage", 42.5, MetricUnit.PERCENT);
        saveBatch(savedAgent.getId(), "memory", "used.memory.percentage", 61.0, MetricUnit.PERCENT);
        saveBatch(savedAgent.getId(), "network", "network.receive.throughput", 1024.0, MetricUnit.BYTES_PER_SECOND);

        List<String> collectors = telemetryBatchRepository
                .findRecentCollectorIds(savedAgent.getId(), Instant.now().minusSeconds(60));

        assertThat(collectors).containsExactlyInAnyOrder("cpu", "memory", "network");

        assertThat(telemetryBatchRepository
                .findFirstByAgentIdAndCollectorIdOrderByTimestampDesc(savedAgent.getId(), "cpu"))
                .isPresent();

        assertThat(telemetryBatchRepository
                .findByAgentIdAndTimestampAfterOrderByTimestampAsc(savedAgent.getId(), Instant.now().minusSeconds(60)))
                .hasSize(3);
    }

    private void saveBatch(Long agentId, String collectorId, String metricName, double value, MetricUnit unit) {

        TelemetryBatchRequest request = new TelemetryBatchRequest();
        request.setCollectorId(collectorId);
        request.setTimestamp(Instant.now());

        MetricRequest metric = new MetricRequest();
        metric.setName(metricName);
        metric.setValue(value);
        metric.setUnit(unit);
        metric.setTimestamp(Instant.now());
        request.setMetrics(List.of(metric));

        var batch = new com.telemtry.telemetryserver.telemetry.domain.model.TelemetryBatch();
        batch.setAgentId(agentId);
        batch.setCollectorId(collectorId);
        batch.setTimestamp(Instant.now());

        var saved = new com.telemtry.telemetryserver.telemetry.domain.model.Metric();
        saved.setName(metricName);
        saved.setValue(value);
        saved.setUnit(unit);
        saved.setTimestamp(Instant.now());
        saved.setCollectorId(collectorId);
        saved.setTelemetryBatch(batch);

        batch.setMetrics(List.of(saved));

        telemetryBatchRepository.save(batch);
    }
}
