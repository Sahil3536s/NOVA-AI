package com.nova.backend.task.service;

import com.nova.backend.task.dto.TaskRequest;
import com.nova.backend.task.dto.TaskResponse;
import com.nova.backend.task.entity.Recurrence;
import com.nova.backend.task.entity.Task;
import com.nova.backend.task.entity.TaskStatus;
import com.nova.backend.task.entity.TaskType;
import com.nova.backend.task.parser.NaturalDateParser;
import com.nova.backend.task.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * TaskService — Core business logic for managing tasks, reminders, and automations.
 */
@Service
public class TaskService {

    private static final Logger logger = LoggerFactory.getLogger(TaskService.class);

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TaskResponse createTask(TaskRequest request) {
        if (request == null || request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Task title cannot be empty");
        }

        String title = request.getTitle().trim();
        LocalDateTime scheduledAt;

        if (request.getScheduledAt() == null || request.getScheduledAt().isBlank()) {
            // Default: 1 hour from now if unscheduled
            scheduledAt = LocalDateTime.now().plusHours(1).withNano(0);
        } else {
            scheduledAt = NaturalDateParser.parse(request.getScheduledAt());
        }

        // Duplicate prevention: Check for existing PENDING task with exact same title within 5-min window
        LocalDateTime windowStart = scheduledAt.minusMinutes(5);
        LocalDateTime windowEnd = scheduledAt.plusMinutes(5);
        List<Task> duplicates = repository.findPotentialDuplicates(title, windowStart, windowEnd);

        if (!duplicates.isEmpty()) {
            Task existing = duplicates.get(0);
            logger.info("Duplicate task detected for title '{}' scheduled at {}. Reusing task ID {}",
                    title, scheduledAt, existing.getId());
            return TaskResponse.from(existing);
        }

        TaskType type = request.getTaskType() != null ? request.getTaskType() : TaskType.REMINDER;
        Recurrence recurrence = request.getRecurrence() != null ? request.getRecurrence() : Recurrence.NONE;

        Task task = new Task(title, request.getDescription(), type, scheduledAt, recurrence);
        Task saved = repository.save(task);

        logger.info("TASK CREATED | ID: {} | Title: '{}' | Scheduled: {} | Recurrence: {}",
                saved.getId(), saved.getTitle(), saved.getScheduledAt(), saved.getRecurrence());

        return TaskResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {
        return repository.findAllByOrderByScheduledAtAsc()
                .stream()
                .map(TaskResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getPendingTasks() {
        return repository.findByStatusOrderByScheduledAtAsc(TaskStatus.PENDING)
                .stream()
                .map(TaskResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long id) {
        return repository.findById(id)
                .map(TaskResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Task not found with ID: " + id));
    }

    @Transactional
    public TaskResponse updateTask(Long id, TaskRequest request) {
        Task task = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Task not found with ID: " + id));

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            task.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getTaskType() != null) {
            task.setTaskType(request.getTaskType());
        }
        if (request.getRecurrence() != null) {
            task.setRecurrence(request.getRecurrence());
        }
        if (request.getScheduledAt() != null && !request.getScheduledAt().isBlank()) {
            task.setScheduledAt(NaturalDateParser.parse(request.getScheduledAt()));
        }

        Task updated = repository.save(task);
        logger.info("TASK UPDATED | ID: {} | Title: '{}'", updated.getId(), updated.getTitle());
        return TaskResponse.from(updated);
    }

    @Transactional
    public TaskResponse completeTask(Long id) {
        Task task = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Task not found with ID: " + id));

        task.setStatus(TaskStatus.COMPLETED);
        Task updated = repository.save(task);
        logger.info("TASK COMPLETED | ID: {} | Title: '{}'", updated.getId(), updated.getTitle());
        return TaskResponse.from(updated);
    }

    @Transactional
    public TaskResponse cancelTask(Long id) {
        Task task = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Task not found with ID: " + id));

        task.setStatus(TaskStatus.CANCELLED);
        Task updated = repository.save(task);
        logger.info("TASK CANCELLED | ID: {} | Title: '{}'", updated.getId(), updated.getTitle());
        return TaskResponse.from(updated);
    }

    @Transactional
    public String cancelTaskByTitle(String titleQuery) {
        if (titleQuery == null || titleQuery.isBlank()) {
            return "Please specify the task title to cancel.";
        }

        String query = titleQuery.trim();
        List<Task> matches = repository.findByTitleContainingIgnoreCaseAndStatus(query, TaskStatus.PENDING);

        if (matches.isEmpty()) {
            return "No active reminder matching '" + query + "' was found.";
        }

        if (matches.size() == 1) {
            Task task = matches.get(0);
            task.setStatus(TaskStatus.CANCELLED);
            repository.save(task);
            logger.info("TASK CANCELLED BY TITLE | ID: {} | Title: '{}'", task.getId(), task.getTitle());
            return "Cancelled reminder: " + task.getTitle() + ".";
        }

        // Multiple matches
        Task taskToCancel = matches.get(0);
        taskToCancel.setStatus(TaskStatus.CANCELLED);
        repository.save(taskToCancel);
        return "Cancelled reminder: " + taskToCancel.getTitle() + " (" + (matches.size() - 1) + " other matching tasks remain).";
    }

    @Transactional
    public void deleteTask(Long id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("Task not found with ID: " + id);
        }
        repository.deleteById(id);
        logger.info("TASK DELETED | ID: {}", id);
    }

    @Transactional
    public int deleteAllTasks() {
        long count = repository.count();
        repository.deleteAll();
        logger.info("ALL TASKS DELETED | Count: {}", count);
        return (int) count;
    }
}
