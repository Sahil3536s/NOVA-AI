package com.nova.backend;

import com.nova.backend.task.dto.TaskRequest;
import com.nova.backend.task.dto.TaskResponse;
import com.nova.backend.task.entity.Recurrence;
import com.nova.backend.task.entity.Task;
import com.nova.backend.task.entity.TaskStatus;
import com.nova.backend.task.entity.TaskType;
import com.nova.backend.task.parser.NaturalDateParser;
import com.nova.backend.task.repository.TaskRepository;
import com.nova.backend.task.scheduler.TaskSchedulerService;
import com.nova.backend.task.service.TaskService;
import com.nova.backend.tools.TaskTools;
import com.nova.backend.agent.ToolResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage 7 — Task & Automation Integration Tests
 */
@SpringBootTest
public class Stage7TaskTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskService taskService;

    @Autowired
    private TaskSchedulerService taskSchedulerService;

    @Autowired
    private TaskTools.CreateReminderTool createReminderTool;

    @Autowired
    private TaskTools.ListRemindersTool listRemindersTool;

    @Autowired
    private TaskTools.CancelReminderTool cancelReminderTool;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
    }

    // ── Test 1: NaturalDateParser handles relative and clock times ───────────
    @Test
    void testNaturalDateParser() {
        LocalDateTime parsedMin = NaturalDateParser.parse("in 30 minutes");
        assertNotNull(parsedMin);
        assertTrue(parsedMin.isAfter(LocalDateTime.now()));

        LocalDateTime parsedTomorrow = NaturalDateParser.parse("tomorrow at 9 AM");
        assertNotNull(parsedTomorrow);
        assertEquals(9, parsedTomorrow.getHour());

        LocalDateTime parsedISO = NaturalDateParser.parse("2026-08-15T10:00:00");
        assertEquals(2026, parsedISO.getYear());
        assertEquals(8, parsedISO.getMonthValue());
        assertEquals(15, parsedISO.getDayOfMonth());
        assertEquals(10, parsedISO.getHour());
    }

    // ── Test 2: Task Service CRUD & Database Persistence ──────────────────────
    @Test
    void testTaskServiceCrud() {
        TaskRequest req = new TaskRequest("Study DSA", "Complete trees section", TaskType.REMINDER, "tomorrow at 7 PM", Recurrence.NONE);
        TaskResponse created = taskService.createTask(req);

        assertNotNull(created.getId());
        assertEquals("Study DSA", created.getTitle());
        assertEquals(TaskStatus.PENDING, created.getStatus());

        List<TaskResponse> pending = taskService.getPendingTasks();
        assertEquals(1, pending.size());

        TaskResponse completed = taskService.completeTask(created.getId());
        assertEquals(TaskStatus.COMPLETED, completed.getStatus());

        List<TaskResponse> pendingAfter = taskService.getPendingTasks();
        assertEquals(0, pendingAfter.size());
    }

    // ── Test 3: Duplicate Task Prevention ─────────────────────────────────────
    @Test
    void testDuplicateTaskPrevention() {
        TaskRequest req1 = new TaskRequest("Submit assignment", "in 1 hour");
        TaskResponse first = taskService.createTask(req1);

        // Attempting to create identical title at same time
        TaskRequest req2 = new TaskRequest("Submit assignment", "in 1 hour");
        TaskResponse second = taskService.createTask(req2);

        // Should return existing task ID instead of creating duplicate
        assertEquals(first.getId(), second.getId());
        assertEquals(1, taskRepository.count());
    }

    // ── Test 4: Title-based Task Cancellation ──────────────────────────────────
    @Test
    void testCancelTaskByTitle() {
        taskService.createTask(new TaskRequest("Pay electric bill", "tomorrow at 5 PM"));
        assertEquals(1, taskService.getPendingTasks().size());

        String result = taskService.cancelTaskByTitle("electric bill");
        assertTrue(result.contains("Cancelled reminder"));
        assertEquals(0, taskService.getPendingTasks().size());
    }

    // ── Test 5: Scheduler Processes Due Tasks & Handles Recurrence ─────────────
    @Test
    void testSchedulerDueTaskExecution() {
        // Create a past task that is due
        LocalDateTime past = LocalDateTime.now().minusMinutes(2);
        Task dueTask = new Task("Take medication", "Daily health", TaskType.REMINDER, past, Recurrence.DAILY);
        taskRepository.save(dueTask);

        // Trigger scheduler
        taskSchedulerService.processDueTasks();

        // Daily task should advance to next occurrence and remain PENDING
        Task updated = taskRepository.findById(dueTask.getId()).orElseThrow();
        assertEquals(TaskStatus.PENDING, updated.getStatus());
        assertTrue(updated.getScheduledAt().isAfter(LocalDateTime.now()));

        // One-time due task
        Task oneTime = new Task("Call doctor", null, TaskType.REMINDER, past, Recurrence.NONE);
        taskRepository.save(oneTime);

        taskSchedulerService.processDueTasks();

        Task updatedOneTime = taskRepository.findById(oneTime.getId()).orElseThrow();
        assertEquals(TaskStatus.COMPLETED, updatedOneTime.getStatus());
    }

    // ── Test 6: TaskTools Integration ──────────────────────────────────────────
    @Test
    void testTaskToolsExecution() {
        // 1. Create reminder tool
        Map<String, Object> createArgs = Map.of("title", "Attend Webinar", "scheduledAt", "tomorrow at 10 AM");
        ToolResult createResult = createReminderTool.execute(createArgs);
        assertTrue(createResult.isSuccess());

        // 2. List reminders tool
        ToolResult listResult = listRemindersTool.execute(Map.of());
        assertTrue(listResult.isSuccess());
        @SuppressWarnings("unchecked")
        Map<String, Object> listData = (Map<String, Object>) listResult.getResult();
        assertEquals(1, listData.get("count"));

        // 3. Cancel reminder tool
        ToolResult cancelResult = cancelReminderTool.execute(Map.of("title", "Webinar"));
        assertTrue(cancelResult.isSuccess());
        assertEquals(0, taskService.getPendingTasks().size());
    }
}
