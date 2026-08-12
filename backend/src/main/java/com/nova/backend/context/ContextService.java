package com.nova.backend.context;

import com.nova.backend.android.AndroidConnectionManager;
import com.nova.backend.memory.service.MemoryService;
import com.nova.backend.task.dto.TaskResponse;
import com.nova.backend.task.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ContextService — Aggregates real-time contextual information for NOVA (Stage 8).
 *
 * Provides:
 * - Current date, time, day of week, timezone
 * - Android Companion connection status
 * - Upcoming pending tasks & overdue tasks
 * - Relevant stored memories
 */
@Service
public class ContextService {

    private static final Logger logger = LoggerFactory.getLogger(ContextService.class);

    @Value("${nova.timezone:Asia/Kolkata}")
    private String timezoneStr;

    private final TaskService taskService;
    private final MemoryService memoryService;
    private final AndroidConnectionManager androidConnectionManager;

    public ContextService(TaskService taskService, MemoryService memoryService, AndroidConnectionManager androidConnectionManager) {
        this.taskService = taskService;
        this.memoryService = memoryService;
        this.androidConnectionManager = androidConnectionManager;
    }

    /**
     * Builds a structured context string for AI agent requests.
     *
     * @param userMessage Message text to find relevant memories
     * @return Formatted context string
     */
    public String buildSystemContext(String userMessage) {
        ZoneId zoneId;
        try {
            zoneId = ZoneId.of(timezoneStr);
        } catch (Exception e) {
            zoneId = ZoneId.of("Asia/Kolkata");
        }

        LocalDateTime now = LocalDateTime.now(zoneId);
        String dateStr = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"));
        String dayOfWeek = now.getDayOfWeek().name();

        List<TaskResponse> pendingTasks = taskService.getPendingTasks();

        // 1. Overdue tasks (scheduledAt < now)
        List<TaskResponse> overdueTasks = pendingTasks.stream()
                .filter(t -> t.getScheduledAt() != null && t.getScheduledAt().isBefore(now))
                .collect(Collectors.toList());

        // 2. Upcoming tasks (scheduledAt >= now, top 5)
        List<TaskResponse> upcomingTasks = pendingTasks.stream()
                .filter(t -> t.getScheduledAt() != null && !t.getScheduledAt().isBefore(now))
                .limit(5)
                .collect(Collectors.toList());

        // 3. Relevant memory context
        String memoryContext = memoryService.getRelevantMemoryContext(userMessage);

        StringBuilder sb = new StringBuilder();
        sb.append("[System Context:\n");
        sb.append("- Current Date: ").append(dateStr).append(" (").append(dayOfWeek).append(")\n");
        sb.append("- Current Time: ").append(timeStr).append(" ").append(zoneId.getId()).append("\n");
        sb.append("- Phone Connected: ").append(androidConnectionManager.isConnected() ? "Yes (" + androidConnectionManager.getConnectedDeviceName() + ")" : "No").append("\n");

        if (!overdueTasks.isEmpty()) {
            sb.append("- OVERDUE TASKS (").append(overdueTasks.size()).append("):\n");
            for (TaskResponse t : overdueTasks) {
                sb.append("  • [ID: ").append(t.getId()).append("] ").append(t.getTitle())
                        .append(" (Scheduled: ").append(t.getScheduledAtFormatted()).append(")\n");
            }
        }

        if (!upcomingTasks.isEmpty()) {
            sb.append("- UPCOMING TASKS (").append(upcomingTasks.size()).append("):\n");
            for (TaskResponse t : upcomingTasks) {
                sb.append("  • [ID: ").append(t.getId()).append("] ").append(t.getTitle())
                        .append(" (Scheduled: ").append(t.getScheduledAtFormatted()).append(")\n");
            }
        }

        if (memoryContext != null && !memoryContext.isBlank()) {
            sb.append("- Stored Memories:\n  ").append(memoryContext.replace("\n", "\n  ")).append("\n");
        }

        sb.append("]");

        logger.debug("Built System Context block for user message");
        return sb.toString();
    }
}
