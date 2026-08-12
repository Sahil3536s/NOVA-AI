package com.nova.backend.settings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UserSettingsService — Manages singleton user configuration for NOVA.
 */
@Service
public class UserSettingsService {

    private static final Logger logger = LoggerFactory.getLogger(UserSettingsService.class);

    private final UserSettingsRepository repository;

    public UserSettingsService(UserSettingsRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public UserSettings getSettings() {
        return repository.findById(1L).orElseGet(() -> {
            UserSettings defaultSettings = new UserSettings();
            logger.info("Initializing default UserSettings singleton");
            return repository.save(defaultSettings);
        });
    }

    @Transactional
    public UserSettings updateSettings(UserSettings incoming) {
        UserSettings existing = getSettings();

        existing.setProactiveEnabled(incoming.isProactiveEnabled());
        existing.setDailySummaryEnabled(incoming.isDailySummaryEnabled());
        existing.setPreReminderMinutes(incoming.getPreReminderMinutes());
        existing.setOverdueNotificationsEnabled(incoming.isOverdueNotificationsEnabled());

        UserSettings saved = repository.save(existing);
        logger.info("NOVA SETTINGS UPDATED | Proactive: {} | DailySummary: {} | LeadTime: {}m | OverdueNotify: {}",
                saved.isProactiveEnabled(), saved.isDailySummaryEnabled(), saved.getPreReminderMinutes(), saved.isOverdueNotificationsEnabled());

        return saved;
    }
}
