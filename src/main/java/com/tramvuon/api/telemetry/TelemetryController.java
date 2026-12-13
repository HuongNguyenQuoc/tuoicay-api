package com.tramvuon.api.telemetry;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/devices/{deviceId}/readings")
public class TelemetryController {
    private final TelemetryService telemetryService;

    public TelemetryController(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    @GetMapping("/latest")
    public SensorReadingResponse latest(@AuthenticationPrincipal Integer userId,
                                        @PathVariable Integer deviceId) {
        return telemetryService.getLatest(userId, deviceId);
    }
}
