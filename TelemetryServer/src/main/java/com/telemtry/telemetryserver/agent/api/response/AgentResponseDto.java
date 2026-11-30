package com.telemtry.telemetryserver.agent.api.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class AgentResponseDto {

    private String agentId;
    private String deviceName;
    private String status;
    private String operatingSystem;
    private String architecture;
    private String javaVersion;
    private String version;
    private LocalDateTime registeredAt;
    private LocalDateTime lastHeartBeat;
    private LocalDateTime lastSeenAt;
    private String installationId;
    private Integer heartbeatIntervalSeconds;
    private long configVersion;
    private List<CollectorResponseDto> collectors = new ArrayList<>();

    /**
     * Only populated immediately after registration, so the caller can store the token.
     * Every read path leaves this empty.
     */
    private String secureKey;
}
