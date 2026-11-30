package com.telemtry.telemetryserver.telemetry.application;

import com.telemtry.telemetryserver.agent.api.CurrentAgentProvider;
import com.telemtry.telemetryserver.agent.application.AgentService;
import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.agent.domain.model.AgentStatus;
import com.telemtry.telemetryserver.agent.domain.repository.AgentRepository;
import com.telemtry.telemetryserver.telemetry.api.request.MetricRequest;
import com.telemtry.telemetryserver.telemetry.api.request.TelemetryBatchRequest;
import com.telemtry.telemetryserver.telemetry.domain.model.Metric;
import com.telemtry.telemetryserver.telemetry.domain.model.TelemetryBatch;
import com.telemtry.telemetryserver.telemetry.domain.repository.TelemetryBatchRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Service
public class AgentTelemetryService {

    private final TelemetryBatchRepository telemetryBatchRepository;
    private final CurrentAgentProvider currentAgentProvider;
    private final AgentRepository agentRepository;
    private final AgentService agentService;

    public AgentTelemetryService(TelemetryBatchRepository telemetryBatchRepository,
                                 @Qualifier("currentAgentProviderImpl")
                                 CurrentAgentProvider currentAgentProvider,
                                 @Qualifier("jpaAgentRepository")
                                 AgentRepository agentRepository,
                                 AgentService agentService) {
        this.telemetryBatchRepository = telemetryBatchRepository;
        this.currentAgentProvider = currentAgentProvider;
        this.agentRepository = agentRepository;
        this.agentService = agentService;
    }


    @Transactional
    public void submitTelemetry(TelemetryBatchRequest batchRequest) {

        Agent agent = currentAgentProvider.currentAgent();

        TelemetryBatch batch = mapToTelemetryBatch(batchRequest, agent.getId());

        telemetryBatchRepository.save(batch);

        // Telemetry arriving is proof of life: refresh liveness markers.
        agent.setStatus(AgentStatus.ONLINE);
        agent.setLastSeenAt(LocalDateTime.now());
        agent.setLastHeartBeat(LocalDateTime.now());
        agentRepository.save(agent);
    }

    /** Authorization gate used by the dashboard services. */
    public long requireOwnedAgentId(String publicId) {
        return agentService.requireOwnedAgentId(publicId);
    }

    private TelemetryBatch mapToTelemetryBatch(TelemetryBatchRequest batchRequest, Long agentId) {

        TelemetryBatch batch = new TelemetryBatch();

        Instant now = Instant.now();

        batch.setAgentId(agentId);
        batch.setCollectorId(batchRequest.getCollectorId());
        batch.setTimestamp(batchRequest.getTimestamp() == null ? now : batchRequest.getTimestamp());

        List<Metric> metrics = new ArrayList<>();

        for (MetricRequest metricRequest : batchRequest.getMetrics()) {

            Metric metric = new Metric();
            metric.setName(metricRequest.getName());
            metric.setValue(metricRequest.getValue());
            metric.setUnit(metricRequest.getUnit());
            metric.setTimestamp(metricRequest.getTimestamp() == null ? now : metricRequest.getTimestamp());
            metric.setCollectorId(batchRequest.getCollectorId());
            metric.setAttributes(metricRequest.getAttributes() == null
                    ? new HashMap<>()
                    : new HashMap<>(metricRequest.getAttributes()));
            metric.setTelemetryBatch(batch);

            metrics.add(metric);
        }

        batch.setMetrics(metrics);

        return batch;
    }
}
