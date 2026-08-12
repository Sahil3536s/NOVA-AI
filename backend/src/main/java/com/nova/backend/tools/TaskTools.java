package com.nova.backend.tools;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;
import com.nova.backend.task.dto.TaskRequest;
import com.nova.backend.task.dto.TaskResponse;
import com.nova.backend.task.entity.Recurrence;
import com.nova.backend.task.entity.TaskType;
import com.nova.backend.task.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Stage 7 Task Tools for NOVA AI Agent.
 *
 * Implements:
 * 1. create_reminder — Creates a scheduled reminder/task
 * 2. list_reminders — Lists pending reminders
 * 3. cancel_reminder — Cancels a reminder by title query
 */
public class TaskTools {

    private static final Logger logger = LoggerFactory.getLogger(TaskTools.class);

    /**
     * Tool: create_reminder
     */
    @Component
    public static class CreateReminderTool implements Tool {

        private final TaskService taskService;

        public CreateReminderTool(TaskService taskService) {
            this.taskService = taskService;
        }

        @Override
        public String getName() {
            return "create_reminder";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> titleProp = new HashMap<>();
            titleProp.put("type", "string");
            titleProp.put("description", "Title or description of what to be reminded about (e.g., 'Study DSA', 'Submit assignment').");

            Map<String, Object> timeProp = new HashMap<>();
            timeProp.put("type", "string");
            timeProp.put("description", "When to schedule the reminder. Accepts ISO timestamp (e.g. '2026-08-11T19:00:00') or natural expressions like 'today at 7 PM', 'tomorrow at 9 AM', 'in 30 minutes', 'Friday at 10 AM'.");

            Map<String, Object> recProp = new HashMap<>();
            recProp.put("type", "string");
            recProp.put("description", "Recurrence pattern: 'NONE', 'DAILY', 'WEEKLY', 'MONTHLY'. Default is 'NONE'.");

            Map<String, Object> props = new HashMap<>();
            props.put("title", titleProp);
            props.put("scheduledAt", timeProp);
            props.put("recurrence", recProp);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", props);
            parameters.put("required", new String[]{"title"});

            return new ToolDefinition(
                    getName(),
                    "Create and schedule a reminder or automation task for the user.",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            if (arguments == null || !arguments.containsKey("title")) {
                return ToolResult.error(getName(), "Missing required argument 'title'");
            }

            String title = arguments.get("title").toString().trim();
            if (title.isBlank()) {
                return ToolResult.error(getName(), "Reminder title cannot be empty");
            }

            String scheduledAtStr = arguments.containsKey("scheduledAt") ? arguments.get("scheduledAt").toString() : "in 1 hour";
            String recStr = arguments.containsKey("recurrence") ? arguments.get("recurrence").toString().toUpperCase() : "NONE";

            Recurrence recurrence;
            try {
                recurrence = Recurrence.valueOf(recStr);
            } catch (Exception e) {
                recurrence = Recurrence.NONE;
            }

            try {
                TaskRequest req = new TaskRequest(title, null, TaskType.REMINDER, scheduledAtStr, recurrence);
                TaskResponse created = taskService.createTask(req);

                Map<String, Object> resMap = new HashMap<>();
                resMap.put("id", created.getId());
                resMap.put("title", created.getTitle());
                resMap.put("scheduledAtFormatted", created.getScheduledAtFormatted());
                resMap.put("recurrence", created.getRecurrence().name());
                resMap.put("status", created.getStatus().name());
                resMap.put("message", "Reminder created for '" + created.getTitle() + "' at " + created.getScheduledAtFormatted());

                return ToolResult.ok(getName(), resMap);

            } catch (Exception e) {
                logger.error("Failed to create reminder via tool: {}", e.getMessage());
                return ToolResult.error(getName(), "Failed to schedule reminder: " + e.getMessage());
            }
        }
    }

    /**
     * Tool: list_reminders
     */
    @Component
    public static class ListRemindersTool implements Tool {

        private final TaskService taskService;

        public ListRemindersTool(TaskService taskService) {
            this.taskService = taskService;
        }

        @Override
        public String getName() {
            return "list_reminders";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", new HashMap<>());

            return new ToolDefinition(
                    getName(),
                    "List all upcoming pending reminders and scheduled tasks.",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            try {
                List<TaskResponse> pending = taskService.getPendingTasks();

                List<Map<String, Object>> summary = pending.stream().map(t -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", t.getId());
                    map.put("title", t.getTitle());
                    map.put("scheduledAt", t.getScheduledAtFormatted());
                    map.put("recurrence", t.getRecurrence().name());
                    return map;
                }).collect(Collectors.toList());

                Map<String, Object> resMap = new HashMap<>();
                resMap.put("count", pending.size());
                resMap.put("reminders", summary);

                return ToolResult.ok(getName(), resMap);

            } catch (Exception e) {
                return ToolResult.error(getName(), "Failed to list reminders: " + e.getMessage());
            }
        }
    }

    /**
     * Tool: cancel_reminder
     */
    @Component
    public static class CancelReminderTool implements Tool {

        private final TaskService taskService;

        public CancelReminderTool(TaskService taskService) {
            this.taskService = taskService;
        }

        @Override
        public String getName() {
            return "cancel_reminder";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> titleProp = new HashMap<>();
            titleProp.put("type", "string");
            titleProp.put("description", "Title or keyword of the reminder to cancel.");

            Map<String, Object> props = new HashMap<>();
            props.put("title", titleProp);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", props);
            parameters.put("required", new String[]{"title"});

            return new ToolDefinition(
                    getName(),
                    "Cancel or delete a scheduled reminder by title.",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            if (arguments == null || !arguments.containsKey("title")) {
                return ToolResult.error(getName(), "Missing required argument 'title'");
            }

            String title = arguments.get("title").toString().trim();
            String resultMessage = taskService.cancelTaskByTitle(title);

            Map<String, Object> resMap = new HashMap<>();
            resMap.put("query", title);
            resMap.put("message", resultMessage);

            return ToolResult.ok(getName(), resMap);
        }
    }
}
