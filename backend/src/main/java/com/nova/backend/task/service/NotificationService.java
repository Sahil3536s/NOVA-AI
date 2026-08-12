package com.nova.backend.task.service;

import com.nova.backend.android.AndroidCommand;
import com.nova.backend.android.AndroidConnectionManager;
import com.nova.backend.task.entity.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * NotificationService — Delivers task reminders and system notifications.
 *
 * Channel 1: Clean structured audit logging (always executed).
 * Channel 2: Android Companion WebSocket push ("show_notification" tool command) if connected.
 * Channel 3: Safe fallback if Android is disconnected (logged smoothly without error).
 */
@Service
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    private final AndroidConnectionManager androidConnectionManager;

    public NotificationService(AndroidConnectionManager androidConnectionManager) {
        this.androidConnectionManager = androidConnectionManager;
    }

    /**
     * Executes the notification for a due task.
     *
     * @param task Due Task entity
     */
    public void notifyTaskDue(Task task) {
        if (task == null) return;

        String title = "NOVA Reminder: " + task.getTitle();
        String message = (task.getDescription() != null && !task.getDescription().isBlank())
                ? task.getDescription()
                : "Scheduled reminder for: " + task.getTitle();

        // 1. Audit Log (always)
        logger.info("\n==================================================");
        logger.info("NOVA SCHEDULER NOTIFICATION");
        logger.info("==================================================");
        logger.info("Task ID:     {}", task.getId());
        logger.info("Task:        {}", task.getTitle());
        logger.info("Type:        {}", task.getTaskType());
        logger.info("Scheduled:   {}", task.getScheduledAt());
        logger.info("Recurrence:  {}", task.getRecurrence());
        logger.info("Status:      {}", task.getStatus());
        logger.info("==================================================\n");

        // 2. Deliver over WebSocket to Android Companion if connected
        if (androidConnectionManager.isConnected()) {
            try {
                AndroidCommand command = new AndroidCommand(
                        "show_notification",
                        Map.of(
                                "title", title,
                                "message", message,
                                "taskId", task.getId()
                        )
                );

                logger.info("Dispatching notification WebSocket command to Android Companion: {}", title);
                androidConnectionManager.sendCommand(command);

            } catch (Exception e) {
                logger.warn("Failed to dispatch WebSocket notification to Android: {}. Using server fallback.", e.getMessage());
            }
        } else {
            logger.info("Android Companion is disconnected. Task notification recorded on server log fallback.");
        }
    }
}
