package com.nova.backend.task.controller;

import com.nova.backend.task.dto.TaskRequest;
import com.nova.backend.task.dto.TaskResponse;
import com.nova.backend.task.service.TaskService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * TaskController — REST endpoints for Task/Reminder management (Stage 7).
 */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private static final Logger logger = LoggerFactory.getLogger(TaskController.class);

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /** GET /api/tasks — List all tasks */
    @GetMapping
    public ResponseEntity<List<TaskResponse>> getAllTasks(@RequestParam(value = "status", required = false) String status) {
        if ("pending".equalsIgnoreCase(status)) {
            return ResponseEntity.ok(taskService.getPendingTasks());
        }
        return ResponseEntity.ok(taskService.getAllTasks());
    }

    /** GET /api/tasks/{id} — Get single task */
    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getTaskById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(taskService.getTaskById(id));
    }

    /** POST /api/tasks — Create task */
    @PostMapping
    public ResponseEntity<TaskResponse> createTask(@RequestBody @Valid TaskRequest request) {
        logger.info("REST request to create task: '{}'", request.getTitle());
        TaskResponse created = taskService.createTask(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /** PUT /api/tasks/{id} — Update task */
    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(@PathVariable("id") Long id, @RequestBody TaskRequest request) {
        logger.info("REST request to update task ID {}", id);
        return ResponseEntity.ok(taskService.updateTask(id, request));
    }

    /** POST /api/tasks/{id}/complete — Mark completed */
    @PostMapping("/{id}/complete")
    public ResponseEntity<TaskResponse> completeTask(@PathVariable("id") Long id) {
        logger.info("REST request to complete task ID {}", id);
        return ResponseEntity.ok(taskService.completeTask(id));
    }

    /** POST /api/tasks/{id}/cancel — Mark cancelled */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<TaskResponse> cancelTask(@PathVariable("id") Long id) {
        logger.info("REST request to cancel task ID {}", id);
        return ResponseEntity.ok(taskService.cancelTask(id));
    }

    /** DELETE /api/tasks/{id} — Delete task */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteTask(@PathVariable("id") Long id) {
        logger.info("REST request to delete task ID {}", id);
        taskService.deleteTask(id);
        return ResponseEntity.ok(Map.of("message", "Task deleted", "id", id));
    }

    /** DELETE /api/tasks — Clear all tasks */
    @DeleteMapping
    public ResponseEntity<Map<String, Object>> deleteAllTasks() {
        logger.info("REST request to clear all tasks");
        int count = taskService.deleteAllTasks();
        return ResponseEntity.ok(Map.of("message", "All tasks deleted", "deletedCount", count));
    }
}
