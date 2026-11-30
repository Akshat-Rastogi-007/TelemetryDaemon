package com.telemtry.telemetryserver.telemetry.api.request;

import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
public class TelemetryBatchRequest {

    /**
     * Collector that produced this batch ("cpu", "memory", "disk", "network").
     * The agent sends one batch per collector per interval.
     */
    private String collectorId;

    private Instant timestamp;

    private List<MetricRequest> metrics = new ArrayList<>();

}
