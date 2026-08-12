package com.nova.backend.settings;

import jakarta.persistence.*;

/**
 * UserSettings — Persistent user configuration entity for NOVA (Stage 8).
 * Stored in SQLite (user_settings table). Singleton record with ID = 1.
 */
@Entity
@Table(name = "user_settings")
public class UserSettings {

    @Id
    private Long id = 1L;

    @Column(nullable = false)
    private boolean proactiveEnabled = true;

    @Column(nullable = false)
    private boolean dailySummaryEnabled = false;

    @Column(nullable = false)
    private int preReminderMinutes = 30;

    @Column(nullable = false)
    private boolean overdueNotificationsEnabled = true;

    public UserSettings() {}

    public UserSettings(boolean proactiveEnabled, boolean dailySummaryEnabled, int preReminderMinutes, boolean overdueNotificationsEnabled) {
        this.id = 1L;
        this.proactiveEnabled = proactiveEnabled;
        this.dailySummaryEnabled = dailySummaryEnabled;
        this.preReminderMinutes = Math.max(0, preReminderMinutes);
        this.overdueNotificationsEnabled = overdueNotificationsEnabled;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public boolean isProactiveEnabled() { return proactiveEnabled; }
    public void setProactiveEnabled(boolean proactiveEnabled) { this.proactiveEnabled = proactiveEnabled; }

    public boolean isDailySummaryEnabled() { return dailySummaryEnabled; }
    public void setDailySummaryEnabled(boolean dailySummaryEnabled) { this.dailySummaryEnabled = dailySummaryEnabled; }

    public int getPreReminderMinutes() { return preReminderMinutes; }
    public void setPreReminderMinutes(int preReminderMinutes) { this.preReminderMinutes = Math.max(0, preReminderMinutes); }

    public boolean isOverdueNotificationsEnabled() { return overdueNotificationsEnabled; }
    public void setOverdueNotificationsEnabled(boolean overdueNotificationsEnabled) { this.overdueNotificationsEnabled = overdueNotificationsEnabled; }
}
