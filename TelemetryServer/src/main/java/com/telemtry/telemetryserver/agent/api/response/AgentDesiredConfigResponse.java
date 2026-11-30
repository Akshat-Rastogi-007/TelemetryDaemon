package com.telemtry.telemetryserver.agent.api.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The configuration the agent should be running. Returned on the heartbeat so a
 * dashboard change takes effect within one heartbeat interval, with no restart.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentDesiredConfigResponse {

    private long version;
    private int heartbeatIntervalSeconds;
    private java.util.List<CollectorConfigResponse> collectors;
}
