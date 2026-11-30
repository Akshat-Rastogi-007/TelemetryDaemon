package com.telemtry.telemetryserver.telemetry.api.response;

import lombok.Data;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class MetricResponse {

    private String name;
    private double value;
    private String unit;
    private Instant timestamp;
    private String collectorId;
    private Map<String, String> attributes = new HashMap<>();

    public static MetricResponse of(String name, double value, String unit, Instant timestamp,
                                   String collectorId, Map<String, String> attributes) {
        MetricResponse response = new MetricResponse();
        response.setName(name);
        response.setValue(value);
        response.setUnit(unit);
        response.setTimestamp(timestamp);
        response.setCollectorId(collectorId);
        response.setAttributes(attributes == null ? new HashMap<>() : attributes);
        return response;
    }
}
