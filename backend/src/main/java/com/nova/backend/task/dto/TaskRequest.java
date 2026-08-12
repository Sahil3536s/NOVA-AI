package com.nova.backend.task.dto;

import com.nova.backend.task.entity.Recurrence;
import com.nova.backend.task.entity.TaskType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * TaskRequest — Incoming payload for creating or updating a task/reminder.
 */
public class TaskRequest {

    @NotBlank(message = "Task title cannot be empty")
    @Size(max = 255, message = "Task title is too long (max 255 characters)")
    private String title;

    private String description;

    private TaskType taskType = TaskType.REMINDER;

    /**
     * ISO timestamp string (e.g., "2026-08-11T19:00:00") OR natural expression ("today at 7 PM").
     */
    private String scheduledAt;

    private Recurrence recurrence = Recurrence.NONE;

    public TaskRequest() {}

    public TaskRequest(String title, String scheduledAt) {
        this.title = title;
        this.scheduledAt = scheduledAt;
    }

    public TaskRequest(String title, String description, TaskType taskType, String scheduledAt, Recurrence recurrence) {
        this.title = title;
        this.description = description;
        this.taskType = taskType != null ? taskType : TaskType.REMINDER;
        this.scheduledAt = scheduledAt;
        this.recurrence = recurrence != null ? recurrence : Recurrence.NONE;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public TaskType getTaskType() { return taskType; }
    public void setTaskType(TaskType taskType) { this.taskType = taskType; }

    public String getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(String scheduledAt) { this.scheduledAt = scheduledAt; }

    public Recurrence getRecurrence() { return recurrence; }
    public void setRecurrence(Recurrence recurrence) { this.recurrence = recurrence; }
}
