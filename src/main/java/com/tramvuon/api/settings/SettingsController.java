package com.tramvuon.api.settings;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public SettingsResponse get(@AuthenticationPrincipal Integer userId) {
        return settingsService.get(userId);
    }

    @PutMapping
    public SettingsResponse update(@AuthenticationPrincipal Integer userId,
                                   @Valid @RequestBody SettingsUpdateRequest request) {
        return settingsService.update(userId, request);
    }
}
