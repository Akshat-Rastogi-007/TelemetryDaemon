package com.telemtry.telemetryserver.telemetry.application;

import com.telemtry.telemetryserver.agent.application.AgentService;
import com.telemtry.telemetryserver.common.exception.ResourceNotFoundException;
import com.telemtry.telemetryserver.telemetry.domain.model.Metric;
import com.telemtry.telemetryserver.telemetry.domain.model.TelemetryBatch;
import com.telemtry.telemetryserver.telemetry.domain.repository.TelemetryBatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TelemetryHistoryService {

    /** Cap on buckets returned per series so charts stay responsive. */
    private static final int MAX_POINTS = 240;

    private final TelemetryBatchRepository telemetryBatchRepository;
    private final AgentService agentService;

    public TelemetryHistoryService(TelemetryBatchRepository telemetryBatchRepository,
                                   AgentService agentService) {
        this.telemetryBatchRepository = telemetryBatchRepository;
        this.agentService = agentService;
    }

    public List<HistoryPoint> getHistory(String publicId, String metricName, String range) {

        // Ownership is enforced here, so one user cannot read another's history.
        long agentId = agentService.requireOwnedAgentId(publicId);

        Instant to = Instant.now();
        Instant from = to.minus(rangeToDuration(range));

        List<TelemetryBatch> batches = telemetryBatchRepository
                .findByAgentIdAndTimestampAfterOrderByTimestampAsc(agentId, from);

        List<HistoryPoint> points = new ArrayList<>();

        for (TelemetryBatch batch : batches) {
            for (Metric metric : batch.getMetrics()) {
                if (metricName.equals(metric.getName())) {
                    points.add(new HistoryPoint(metric.getTimestamp(), metric.getValue()));
                }
            }
        }

        points.sort(Comparator.comparing(HistoryPoint::getTimestamp));

        return downsample(points, MAX_POINTS);
    }

    static Duration rangeToDuration(String range) {
        if (range == null) {
            return Duration.ofHours(1);
        }
        return switch (range.trim().toLowerCase()) {
            case "30m" -> Duration.ofMinutes(30);
            case "24h" -> Duration.ofHours(24);
            case "7d" -> Duration.ofDays(7);
            default -> Duration.ofHours(1);
        };
    }

    /**
     * Averages points into at most maxPoints buckets, preserving the time span.
     * Without this, a 7-day range at a 15s interval would return tens of thousands of points.
     */
    private static List<HistoryPoint> downsample(List<HistoryPoint> points, int maxPoints) {

        if (points.size() <= maxPoints) {
            return points;
        }

        int bucketSize = (int) Math.ceil((double) points.size() / maxPoints);
        List<HistoryPoint> result = new ArrayList<>();

        for (int i = 0; i < points.size(); i += bucketSize) {

            int end = Math.min(i + bucketSize, points.size());
            List<HistoryPoint> bucket = points.subList(i, end);

            double sum = 0;
            Instant mid = bucket.get(bucket.size() / 2).timestamp();

            for (HistoryPoint point : bucket) {
                sum += point.value();
            }

            result.add(new HistoryPoint(mid, sum / bucket.size()));
        }

        return result;
    }

    public record HistoryPoint(Instant timestamp, double value) {
        public Instant getTimestamp() {
            return timestamp;
        }

        public double getValue() {
            return value;
        }
    }
}
