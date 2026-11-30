package com.telemtry.telemetryserver.telemetry.api.response;

import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Latest telemetry for one agent, merged across every collector so the dashboard
 * sees CPU, memory, disk and network in a single response.
 */
@Data
public class AgentTelemetryResponse {

    private String agentId;
    private Instant timestamp;
    private List<CollectorTelemetry> collectors = new ArrayList<>();

    @Data
    public static class CollectorTelemetry {
        private String collectorId;
        private Instant timestamp;
        private List<MetricResponse> metrics = new ArrayList<>();
    }
}
