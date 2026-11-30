package com.telemtry.telemetryserver.agent.api.request;

import com.telemtry.telemetryserver.agent.domain.model.AuthType;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class AgentRequestDto {

    private String deviceName;
    private AuthType authType;
    private float version;

    @NotBlank
    private String installationId;

    private String javaVersion;
    private String operatingSystem;
    private String architecture;

    private List<CollectorRequestDto> collectors;

}
