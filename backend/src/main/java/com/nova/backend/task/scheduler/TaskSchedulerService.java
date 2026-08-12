package com.nova.backend.task.scheduler;

import com.nova.backend.task.entity.Recurrence;
import com.nova.backend.task.entity.Task;
import com.nova.backend.task.entity.TaskStatus;
import com.nova.backend.task.repository.TaskRepository;
import com.nova.backend.task.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * TaskSchedulerService — Spring Boot background scheduler for executing due tasks.
 * Runs every 5 seconds to check for due reminders/automations.
 *
 * Guarantees:
 * - Prevents duplicate executions.
 * - Auto-advances recurring tasks (DAILY, WEEKLY, MONTHLY) without creating thousands of DB records.
 * - Marks one-time tasks as COMPLETED.
 */
@Service
public class TaskSchedulerService {

    private static final Logger logger = LoggerFactory.getLogger(TaskSchedulerService.class);

    private final TaskRepository repository;
    private final NotificationService notificationService;

    public TaskSchedulerService(TaskRepository repository, NotificationService notificationService) {
        this.repository = repository;
        this.notificationService = notificationService;
        logger.info("TaskSchedulerService initialized (poll interval: 5000ms)");
    }

    /**
     * Periodically polls database for due tasks and executes them.
     */
    @Scheduled(fixedRate = 5000)
    @Transactional
    public void processDueTasks() {
        LocalDateTime now = LocalDateTime.now();
        List<Task> dueTasks = repository.findDueTasks(TaskStatus.PENDING, now);

        if (dueTasks.isEmpty()) {
            return;
        }

        logger.info("TaskScheduler found {} due task(s) to process", dueTasks.size());

        for (Task task : dueTasks) {
            try {
                // 1. Deliver notification
                notificationService.notifyTaskDue(task);

                // 2. Handle recurrence / completion
                if (task.getRecurrence() == Recurrence.NONE || task.getRecurrence() == null) {
                    task.setStatus(TaskStatus.COMPLETED);
                    logger.info("NOVA SCHEDULER | Task ID: {} | Task: {} | Scheduled: {} | Action: EXECUTED | Status: COMPLETED",
                            task.getId(), task.getTitle(), task.getScheduledAt());
                } else {
                    // Recurrent task: advance scheduledAt to next occurrence and remain PENDING
                    LocalDateTime nextOccurrence = calculateNextOccurrence(task.getScheduledAt(), task.getRecurrence());
                    task.setScheduledAt(nextOccurrence);
                    logger.info("NOVA SCHEDULER | Task ID: {} | Task: {} | Action: EXECUTED (RECURRING) | Next Scheduled: {}",
                            task.getId(), task.getTitle(), nextOccurrence);
                }

                repository.save(task);

            } catch (Exception e) {
                logger.error("NOVA SCHEDULER FAILED | Task ID: {} | Error: {}", task.getId(), e.getMessage(), e);
            }
        }
    }

    private LocalDateTime calculateNextOccurrence(LocalDateTime current, Recurrence recurrence) {
        LocalDateTime next = current;
        LocalDateTime now = LocalDateTime.now();

        // Advance until the next occurrence is strictly in the future
        while (!next.isAfter(now)) {
            switch (recurrence) {
                case DAILY -> next = next.plusDays(1);
                case WEEKLY -> next = next.plusWeeks(1);
                case MONTHLY -> next = next.plusMonths(1);
                default -> { return next.plusDays(1); }
            }
        }
        return next;
    }
}
