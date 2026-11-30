package com.telemtry.telemetryserver.agent.api.controller;

import com.telemtry.telemetryserver.agent.api.response.AgentResponseDto;
import com.telemtry.telemetryserver.agent.api.response.InfrastructureSummaryDto;
import com.telemtry.telemetryserver.agent.application.AgentService;
import com.telemtry.telemetryserver.common.domain.ApiResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/app/dashboard/agent/")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }


    @GetMapping("/all-agents/")
    public ResponseEntity<ApiResponseDto<?>> getAllAgents() {

        List<AgentResponseDto> allAgents = agentService.getAllAgents();

        return new ResponseEntity<>(
                new ApiResponseDto<>(allAgents, HttpStatus.OK, "Agents retrieved"),
                HttpStatus.OK
        );
    }


    @GetMapping("/summary/")
    public ResponseEntity<ApiResponseDto<?>> getSummary() {

        InfrastructureSummaryDto summary = agentService.getSummary();

        return new ResponseEntity<>(
                new ApiResponseDto<>(summary, HttpStatus.OK, "Summary retrieved"),
                HttpStatus.OK
        );
    }


    @GetMapping("/{id}")
    public ResponseEntity<ApiResponseDto<?>> getAgentById(@PathVariable String id) {

        AgentResponseDto agentResponseDto = agentService.findByPublicId(id);

        return new ResponseEntity<>(
                new ApiResponseDto<>(agentResponseDto, HttpStatus.OK, "Agent retrieved"),
                HttpStatus.OK
        );
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponseDto<?>> deleteAgent(@PathVariable String id) {

        agentService.deleteAgent(id);

        return new ResponseEntity<>(
                new ApiResponseDto<>(null, HttpStatus.OK, "Agent deleted successfully"),
                HttpStatus.OK
        );
    }
}
