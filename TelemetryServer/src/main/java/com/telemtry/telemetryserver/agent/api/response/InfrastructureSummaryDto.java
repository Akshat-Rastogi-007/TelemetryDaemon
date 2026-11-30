package com.telemtry.telemetryserver.agent.api.response;

import lombok.Data;

@Data
public class InfrastructureSummaryDto {

    private long totalAgents;
    private long onlineAgents;
    private long offlineAgents;
}
