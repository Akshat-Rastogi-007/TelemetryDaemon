package com.telemtry.telemetryserver.agent.api.controller;

import com.telemtry.telemetryserver.agent.api.request.AgentConfigUpdateRequest;
import com.telemtry.telemetryserver.agent.api.response.AgentDesiredConfigResponse;
import com.telemtry.telemetryserver.agent.application.AgentConfigService;
import com.telemtry.telemetryserver.common.domain.ApiResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Remote agent configuration. Changes are stored on the server and pushed to the
 * agent on its next heartbeat, so the agent applies them without restarting.
 */
@RestController
@RequestMapping("/app/dashboard/agent/")
public class AgentConfigController {

    private final AgentConfigService agentConfigService;

    public AgentConfigController(AgentConfigService agentConfigService) {
        this.agentConfigService = agentConfigService;
    }

    @PutMapping("/{id}/config/")
    public ResponseEntity<ApiResponseDto<?>> updateConfig(@PathVariable String id,
                                                          @RequestBody @Valid AgentConfigUpdateRequest request) {

        AgentDesiredConfigResponse config = agentConfigService.update(id, request);

        return new ResponseEntity<>(
                new ApiResponseDto<>(config, HttpStatus.OK, "Configuration updated"),
                HttpStatus.OK
        );
    }
}
