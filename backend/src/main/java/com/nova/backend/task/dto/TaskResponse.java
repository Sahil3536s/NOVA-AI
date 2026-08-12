package com.nova.backend.task.dto;

import com.nova.backend.task.entity.Recurrence;
import com.nova.backend.task.entity.Task;
import com.nova.backend.task.entity.TaskStatus;
import com.nova.backend.task.entity.TaskType;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * TaskResponse — DTO returned to frontend or formatted for AI context.
 */
public class TaskResponse {

    private Long id;
    private String title;
    private String description;
    private TaskType taskType;
    private TaskStatus status;
    private LocalDateTime scheduledAt;
    private String scheduledAtFormatted;
    private Recurrence recurrence;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public TaskResponse() {}

    public static TaskResponse from(Task task) {
        TaskResponse dto = new TaskResponse();
        dto.setId(task.getId());
        dto.setTitle(task.getTitle());
        dto.setDescription(task.getDescription());
        dto.setTaskType(task.getTaskType());
        dto.setStatus(task.getStatus());
        dto.setScheduledAt(task.getScheduledAt());
        if (task.getScheduledAt() != null) {
            dto.setScheduledAtFormatted(task.getScheduledAt().format(DISPLAY_FORMATTER));
        }
        dto.setRecurrence(task.getRecurrence());
        dto.setCreatedAt(task.getCreatedAt());
        dto.setUpdatedAt(task.getUpdatedAt());
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public TaskType getTaskType() { return taskType; }
    public void setTaskType(TaskType taskType) { this.taskType = taskType; }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }

    public String getScheduledAtFormatted() { return scheduledAtFormatted; }
    public void setScheduledAtFormatted(String scheduledAtFormatted) { this.scheduledAtFormatted = scheduledAtFormatted; }

    public Recurrence getRecurrence() { return recurrence; }
    public void setRecurrence(Recurrence recurrence) { this.recurrence = recurrence; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
