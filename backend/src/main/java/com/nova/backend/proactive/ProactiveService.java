package com.nova.backend.proactive;

import com.nova.backend.notification.NotificationItemService;
import com.nova.backend.settings.UserSettings;
import com.nova.backend.settings.UserSettingsService;
import com.nova.backend.task.dto.TaskResponse;
import com.nova.backend.task.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ProactiveService — Periodic engine inspecting context for proactive notifications (Stage 8).
 *
 * Runs every 30 seconds:
 * 1. Lead-time pre-reminders (e.g., 30 mins before task scheduledAt).
 * 2. Overdue task warnings (with 2-hour cooldown per task).
 * 3. Daily summary (morning summary if enabled).
 */
@Service
public class ProactiveService {

    private static final Logger logger = LoggerFactory.getLogger(ProactiveService.class);

    private final UserSettingsService settingsService;
    private final TaskService taskService;
    private final NotificationItemService notificationService;

    // Track pre-notified task IDs to avoid duplicates
    private final Set<Long> notifiedPreReminders = Collections.newSetFromMap(new ConcurrentHashMap<>());

    // Cooldown map for overdue notifications: taskId -> LocalDateTime of last notification
    private final Map<Long, LocalDateTime> overdueCooldowns = new ConcurrentHashMap<>();

    // Track date of last generated daily summary
    private LocalDate lastDailySummaryDate = null;

    public ProactiveService(UserSettingsService settingsService, TaskService taskService, NotificationItemService notificationService) {
        this.settingsService = settingsService;
        this.taskService = taskService;
        this.notificationService = notificationService;
        logger.info("ProactiveService initialized (inspection rate: 30000ms)");
    }

    public void resetState() {
        this.notifiedPreReminders.clear();
        this.overdueCooldowns.clear();
        this.lastDailySummaryDate = null;
    }

    @Scheduled(fixedRate = 30000)
    public void runProactiveInspection() {
        UserSettings settings = settingsService.getSettings();

        if (!settings.isProactiveEnabled()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        List<TaskResponse> pendingTasks = taskService.getPendingTasks();

        // 1. Pre-Reminder Check
        checkPreReminders(pendingTasks, now, settings.getPreReminderMinutes());

        // 2. Overdue Task Check
        if (settings.isOverdueNotificationsEnabled()) {
            checkOverdueTasks(pendingTasks, now);
        }

        // 3. Daily Summary Check
        if (settings.isDailySummaryEnabled()) {
            checkDailySummary(pendingTasks, now);
        }
    }

    private void checkPreReminders(List<TaskResponse> tasks, LocalDateTime now, int preReminderMinutes) {
        if (preReminderMinutes <= 0) return;

        LocalDateTime windowEnd = now.plusMinutes(preReminderMinutes);

        for (TaskResponse task : tasks) {
            if (task.getScheduledAt() == null) continue;

            // Is the task scheduled between now and windowEnd?
            if (task.getScheduledAt().isAfter(now) && task.getScheduledAt().isBefore(windowEnd)) {
                if (!notifiedPreReminders.contains(task.getId())) {
                    long minutesLeft = ChronoUnit.MINUTES.between(now, task.getScheduledAt());
                    if (minutesLeft <= 0) minutesLeft = 1;

                    String title = "Upcoming Reminder";
                    String message = "Your upcoming task '" + task.getTitle() + "' starts in " + minutesLeft + " minute" + (minutesLeft == 1 ? "" : "s") + ".";

                    logger.info("NOVA PROACTIVE ENGINE | Task ID: {} | Trigger: PRE_REMINDER | Action: NOTIFICATION_CREATED", task.getId());
                    notificationService.createNotification(title, message, "PRE_REMINDER", task.getId());

                    notifiedPreReminders.add(task.getId());
                }
            }
        }
    }

    private void checkOverdueTasks(List<TaskResponse> tasks, LocalDateTime now) {
        for (TaskResponse task : tasks) {
            if (task.getScheduledAt() == null) continue;

            // Is the task past due by at least 1 minute?
            if (task.getScheduledAt().isBefore(now.minusMinutes(1))) {
                LocalDateTime lastNotified = overdueCooldowns.get(task.getId());

                // Cooldown: notify at most once every 2 hours
                if (lastNotified == null || lastNotified.isBefore(now.minusHours(2))) {
                    String title = "Overdue Task Warning";
                    String message = "You have an overdue task: '" + task.getTitle() + "' (was scheduled for " + task.getScheduledAtFormatted() + ").";

                    logger.info("NOVA PROACTIVE ENGINE | Task ID: {} | Trigger: OVERDUE | Action: NOTIFICATION_CREATED", task.getId());
                    notificationService.createNotification(title, message, "OVERDUE", task.getId());

                    overdueCooldowns.put(task.getId(), now);
                }
            }
        }
    }

    private void checkDailySummary(List<TaskResponse> tasks, LocalDateTime now) {
        LocalDate today = now.toLocalDate();

        // Generate daily summary between 8 AM and 11 AM if not generated today
        if (now.getHour() >= 8 && now.getHour() <= 11) {
            if (lastDailySummaryDate == null || !lastDailySummaryDate.equals(today)) {
                int pendingCount = tasks.size();
                String title = "Good Morning!";
                String message = "You have " + pendingCount + " pending task" + (pendingCount == 1 ? "" : "s") + " scheduled.";

                logger.info("NOVA PROACTIVE ENGINE | Trigger: DAILY_SUMMARY | Action: NOTIFICATION_CREATED");
                notificationService.createNotification(title, message, "DAILY_SUMMARY", null);

                lastDailySummaryDate = today;
            }
        }
    }
}
