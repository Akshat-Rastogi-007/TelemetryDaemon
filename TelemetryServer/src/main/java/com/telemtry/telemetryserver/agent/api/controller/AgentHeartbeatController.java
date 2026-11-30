package com.telemtry.telemetryserver.agent.api.controller;


import com.telemtry.telemetryserver.agent.api.response.AgentDesiredConfigResponse;
import com.telemtry.telemetryserver.agent.application.AgentConfigurationService;
import com.telemtry.telemetryserver.common.domain.ApiResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/app/agent/heartbeat/")
@RestController
public class AgentHeartbeatController {


    private final AgentConfigurationService agentConfigurationService;


    public AgentHeartbeatController(AgentConfigurationService agentConfigurationService) {
        this.agentConfigurationService = agentConfigurationService;
    }


    /**
     * Heartbeat doubles as a config poll: the response carries the agent's
     * desired configuration so changes apply without a restart.
     */
    @PutMapping("/")
    public ResponseEntity<ApiResponseDto<?>> heartbeatCheck(){

        AgentDesiredConfigResponse config = agentConfigurationService.agentHeartbeatCheck();

        return new ResponseEntity<>(
                new ApiResponseDto<>(
                        config,
                        HttpStatus.OK,
                        "Heartbeat acknowledged"
                ),
                HttpStatus.OK
        );
    }
}
