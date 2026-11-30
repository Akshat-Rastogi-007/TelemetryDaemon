package com.telemtry.telemetryserver.agent.api.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CollectorResponseDto {

    private String collectorId;
    private boolean enabled;
    private int intervalSeconds;
}
