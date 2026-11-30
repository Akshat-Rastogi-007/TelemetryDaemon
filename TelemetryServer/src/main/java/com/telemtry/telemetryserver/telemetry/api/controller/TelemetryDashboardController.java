package com.telemtry.telemetryserver.telemetry.api.controller;

import com.telemtry.telemetryserver.common.domain.ApiResponseDto;
import com.telemtry.telemetryserver.telemetry.api.response.AgentTelemetryResponse;
import com.telemtry.telemetryserver.telemetry.application.TelemetryDashboardService;
import com.telemtry.telemetryserver.telemetry.application.TelemetryHistoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/app/telemetry/dashboard/")
public class TelemetryDashboardController {

    private final TelemetryDashboardService telemetryDashboardService;
    private final TelemetryHistoryService telemetryHistoryService;

    public TelemetryDashboardController(TelemetryDashboardService telemetryDashboardService,
                                        TelemetryHistoryService telemetryHistoryService) {
        this.telemetryDashboardService = telemetryDashboardService;
        this.telemetryHistoryService = telemetryHistoryService;
    }


    @GetMapping("/{id}")
    public ResponseEntity<ApiResponseDto<?>> getTelemetryData(@PathVariable String id) {

        AgentTelemetryResponse batch = telemetryDashboardService.getLatest(id);

        return new ResponseEntity<>(
                new ApiResponseDto<>(batch, HttpStatus.OK, "Latest metrics retrieved"),
                HttpStatus.OK
        );
    }


    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponseDto<?>> getHistory(@PathVariable String id,
                                                        @RequestParam String metric,
                                                        @RequestParam(defaultValue = "1h") String range) {

        List<TelemetryHistoryService.HistoryPoint> points =
                telemetryHistoryService.getHistory(id, metric, range);

        return new ResponseEntity<>(
                new ApiResponseDto<>(points, HttpStatus.OK, "History retrieved"),
                HttpStatus.OK
        );
    }
}
