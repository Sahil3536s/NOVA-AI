package com.nova.backend.settings;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * SettingsController — REST API for NOVA settings management (Stage 8).
 * Endpoints: GET /api/settings, PUT /api/settings
 */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final UserSettingsService settingsService;

    public SettingsController(UserSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public ResponseEntity<UserSettings> getSettings() {
        return ResponseEntity.ok(settingsService.getSettings());
    }

    @PutMapping
    public ResponseEntity<UserSettings> updateSettings(@RequestBody UserSettings settings) {
        if (settings.getPreReminderMinutes() < 0) {
            throw new IllegalArgumentException("Pre-reminder lead time cannot be negative");
        }
        return ResponseEntity.ok(settingsService.updateSettings(settings));
    }
}
