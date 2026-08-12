package com.nova.backend.task.repository;

import com.nova.backend.task.entity.Task;
import com.nova.backend.task.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Spring Data JPA Repository for Task entities.
 */
@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByStatusOrderByScheduledAtAsc(TaskStatus status);

    List<Task> findAllByOrderByScheduledAtAsc();

    /**
     * Finds tasks due for execution (scheduledAt <= now AND status = PENDING).
     */
    @Query("SELECT t FROM Task t WHERE t.status = :status AND t.scheduledAt <= :now ORDER BY t.scheduledAt ASC")
    List<Task> findDueTasks(@Param("status") TaskStatus status, @Param("now") LocalDateTime now);

    /**
     * Search for tasks by title substring matching pending status.
     */
    @Query("SELECT t FROM Task t WHERE LOWER(t.title) LIKE LOWER(CONCAT('%', :title, '%')) AND t.status = :status")
    List<Task> findByTitleContainingIgnoreCaseAndStatus(@Param("title") String title, @Param("status") TaskStatus status);

    /**
     * Duplicate detection: Find pending tasks with exact title (case-insensitive) scheduled within a window.
     */
    @Query("SELECT t FROM Task t WHERE LOWER(t.title) = LOWER(:title) AND t.status = 'PENDING' AND t.scheduledAt BETWEEN :startWindow AND :endWindow")
    List<Task> findPotentialDuplicates(@Param("title") String title,
                                        @Param("startWindow") LocalDateTime startWindow,
                                        @Param("endWindow") LocalDateTime endWindow);
}
