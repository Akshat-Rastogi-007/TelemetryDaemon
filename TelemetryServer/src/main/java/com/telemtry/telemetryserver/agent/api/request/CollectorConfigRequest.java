package com.telemtry.telemetryserver.agent.api.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CollectorConfigRequest {

    @NotBlank
    private String collectorId;

    private Boolean enabled;

    @Min(1)
    @Max(3600)
    private Integer intervalSeconds;
}
