package com.telemtry.telemetryserver.agent.api.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Desired agent configuration submitted from the dashboard.
 * Every field is optional; omitted values are left unchanged.
 */
@Data
public class AgentConfigUpdateRequest {

    @Min(5)
    @Max(600)
    private Integer heartbeatIntervalSeconds;

    private List<CollectorConfigRequest> collectors = new ArrayList<>();
}
