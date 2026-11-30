package com.telemtry.telemetryserver.agent.api.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CollectorConfigResponse {

    private String collectorId;
    private boolean enabled;
    private int intervalSeconds;
}
