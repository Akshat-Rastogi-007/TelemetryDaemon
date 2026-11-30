package com.telemtry.telemetryserver.telemetry.application;

import com.telemtry.telemetryserver.agent.api.response.AgentDesiredConfigResponse;
import com.telemtry.telemetryserver.agent.api.response.CollectorConfigResponse;
import com.telemtry.telemetryserver.agent.application.AgentConfigService;
import com.telemtry.telemetryserver.agent.application.AgentService;
import com.telemtry.telemetryserver.agent.domain.model.Agent;
import com.telemtry.telemetryserver.common.exception.ResourceNotFoundException;
import com.telemtry.telemetryserver.telemetry.api.response.AgentTelemetryResponse;
import com.telemtry.telemetryserver.telemetry.api.response.MetricResponse;
import com.telemtry.telemetryserver.telemetry.domain.model.TelemetryBatch;
import com.telemtry.telemetryserver.telemetry.domain.repository.TelemetryBatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class TelemetryDashboardService {

    /**
     * A collector reporting at interval N is considered current for 3x N (with a
     * floor). Keeps a disabled collector's stale rows out of the latest view, and
     * also tolerates one missed cycle.
     */
    private static final long MIN_FRESHNESS_SECONDS = 60;

    private final TelemetryBatchRepository telemetryBatchRepository;
    private final AgentService agentService;
    private final AgentConfigService agentConfigService;

    public TelemetryDashboardService(TelemetryBatchRepository telemetryBatchRepository,
                                     AgentService agentService,
                                     AgentConfigService agentConfigService) {
        this.telemetryBatchRepository = telemetryBatchRepository;
        this.agentService = agentService;
        this.agentConfigService = agentConfigService;
    }


    public AgentTelemetryResponse getLatest(String publicId) {

        // Ownership is enforced here, so one user cannot read another's telemetry.
        long agentId = agentService.requireOwnedAgentId(publicId);

        Agent agent = agentService.requireOwnedAgent(publicId);

        AgentDesiredConfigResponse desired = agentConfigService.desiredConfig(agent);

        Map<String, Integer> intervals = desired.getCollectors().stream()
                .collect(Collectors.toMap(
                        CollectorConfigResponse::getCollectorId,
                        CollectorConfigResponse::getIntervalSeconds,
                        (a, b) -> a));

        Set<String> disabled = desired.getCollectors().stream()
                .filter(c -> !c.isEnabled())
                .map(CollectorConfigResponse::getCollectorId)
                .collect(Collectors.toSet());

        Instant now = Instant.now();

        // Look back far enough to cover the slowest collector, then filter per collector.
        long widest = Math.max(MIN_FRESHNESS_SECONDS, intervals.values().stream()
                .mapToLong(Integer::longValue).max().orElse(MIN_FRESHNESS_SECONDS) * 3);

        Instant since = now.minusSeconds(widest);

        List<String> recentCollectors = telemetryBatchRepository.findRecentCollectorIds(agentId, since);

        AgentTelemetryResponse response = new AgentTelemetryResponse();
        response.setAgentId(publicId);

        Instant newest = null;

        for (String collectorId : recentCollectors) {

            if (disabled.contains(collectorId)) {
                continue;
            }

            Optional<TelemetryBatch> latest =
                    telemetryBatchRepository.findFirstByAgentIdAndCollectorIdOrderByTimestampDesc(
                            agentId, collectorId);

            if (latest.isEmpty()) {
                continue;
            }

            TelemetryBatch batch = latest.get();

            long freshness = Math.max(MIN_FRESHNESS_SECONDS,
                    intervals.getOrDefault(collectorId, 15) * 3L);

            if (batch.getTimestamp().isBefore(now.minusSeconds(freshness))) {
                continue;
            }

            AgentTelemetryResponse.CollectorTelemetry collector = new AgentTelemetryResponse.CollectorTelemetry();
            collector.setCollectorId(collectorId);
            collector.setTimestamp(batch.getTimestamp());
            collector.setMetrics(batch.getMetrics().stream().map(TelemetryDashboardService::toMetricResponse).toList());

            response.getCollectors().add(collector);

            if (newest == null || batch.getTimestamp().isAfter(newest)) {
                newest = batch.getTimestamp();
            }
        }

        if (response.getCollectors().isEmpty()) {
            throw new ResourceNotFoundException("No current telemetry from " + publicId);
        }

        response.getCollectors().sort(Comparator.comparing(AgentTelemetryResponse.CollectorTelemetry::getCollectorId));
        response.setTimestamp(newest);

        return response;
    }

    private static MetricResponse toMetricResponse(com.telemtry.telemetryserver.telemetry.domain.model.Metric metric) {
        return MetricResponse.of(
                metric.getName(),
                metric.getValue(),
                metric.getUnit() == null ? null : metric.getUnit().name(),
                metric.getTimestamp(),
                metric.getCollectorId(),
                metric.getAttributes() == null ? null : new HashMap<>(metric.getAttributes())
        );
    }
}
