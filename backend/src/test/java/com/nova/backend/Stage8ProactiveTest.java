package com.nova.backend;

import com.nova.backend.context.ContextService;
import com.nova.backend.notification.NotificationItem;
import com.nova.backend.notification.NotificationItemService;
import com.nova.backend.notification.NotificationRepository;
import com.nova.backend.proactive.ProactiveService;
import com.nova.backend.settings.UserSettings;
import com.nova.backend.settings.UserSettingsRepository;
import com.nova.backend.settings.UserSettingsService;
import com.nova.backend.task.dto.TaskRequest;
import com.nova.backend.task.repository.TaskRepository;
import com.nova.backend.task.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage 8 — Proactive & Context-Aware Assistant Integration Tests
 */
@SpringBootTest
public class Stage8ProactiveTest {

    @Autowired
    private ContextService contextService;

    @Autowired
    private UserSettingsService settingsService;

    @Autowired
    private UserSettingsRepository userSettingsRepository;

    @Autowired
    private NotificationItemService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TaskService taskService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ProactiveService proactiveService;

    private static final DateTimeFormatter TEST_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
        taskRepository.deleteAll();
        userSettingsRepository.deleteAll();
        settingsService.updateSettings(new UserSettings(true, false, 30, true));
        proactiveService.resetState();
    }

    // ── Test 1: ContextService compiles real date/time & task context ─────────
    @Test
    void testContextServiceBuilding() {
        taskService.createTask(new TaskRequest("Prepare slides", "in 1 hour"));
        String context = contextService.buildSystemContext("slides");

        assertNotNull(context);
        assertTrue(context.contains("Current Date:"));
        assertTrue(context.contains("Current Time:"));
        assertTrue(context.contains("Prepare slides"));
    }

    // ── Test 2: UserSettings GET, PUT, and Defaults ─────────────────────────
    @Test
    void testUserSettingsManagement() {
        UserSettings initial = settingsService.getSettings();
        assertNotNull(initial);
        assertTrue(initial.isProactiveEnabled());
        assertEquals(30, initial.getPreReminderMinutes());

        UserSettings updatePayload = new UserSettings(true, true, 15, true);
        UserSettings updated = settingsService.updateSettings(updatePayload);

        assertEquals(15, updated.getPreReminderMinutes());
        assertTrue(updated.isDailySummaryEnabled());
    }

    // ── Test 3: Notification Center Operations ──────────────────────────────
    @Test
    void testNotificationCenter() {
        NotificationItem n1 = notificationService.createNotification("Pre-reminder", "Task starts in 30 mins", "PRE_REMINDER", 1L);
        NotificationItem n2 = notificationService.createNotification("Overdue", "Task is past due", "OVERDUE", 2L);

        assertEquals(2, notificationService.getUnreadCount());

        notificationService.markAsRead(n1.getId());
        assertEquals(1, notificationService.getUnreadCount());

        notificationService.markAllAsRead();
        assertEquals(0, notificationService.getUnreadCount());

        List<NotificationItem> list = notificationService.getAllNotifications();
        assertEquals(2, list.size());
    }

    // ── Test 4: Proactive Engine Pre-Reminder Detection & Cooldown ────────────
    @Test
    void testProactivePreReminderEngine() {
        // Create a task scheduled 20 minutes from now (within 30-min lead time)
        LocalDateTime future = LocalDateTime.now().plusMinutes(20);
        taskService.createTask(new TaskRequest("Interview Call", null, null, future.format(TEST_FORMATTER), null));

        // Trigger proactive engine inspection
        proactiveService.runProactiveInspection();

        List<NotificationItem> notifs = notificationService.getAllNotifications()
                .stream().filter(n -> "PRE_REMINDER".equals(n.getType())).toList();
        assertEquals(1, notifs.size());
        assertEquals("PRE_REMINDER", notifs.get(0).getType());
        assertTrue(notifs.get(0).getMessage().contains("Interview Call"));

        // Running inspection again should NOT produce duplicate notification
        proactiveService.runProactiveInspection();
        long preNotifCount = notificationService.getAllNotifications()
                .stream().filter(n -> "PRE_REMINDER".equals(n.getType())).count();
        assertEquals(1, preNotifCount);
    }

    // ── Test 5: Proactive Engine Overdue Task Detection & Cooldown ───────────
    @Test
    void testProactiveOverdueEngine() {
        // Create a past task scheduled 10 minutes ago
        LocalDateTime past = LocalDateTime.now().minusMinutes(10);
        taskService.createTask(new TaskRequest("Submit Project", null, null, past.format(TEST_FORMATTER), null));

        proactiveService.runProactiveInspection();

        List<NotificationItem> notifs = notificationService.getAllNotifications()
                .stream().filter(n -> "OVERDUE".equals(n.getType())).toList();
        assertEquals(1, notifs.size());
        assertEquals("OVERDUE", notifs.get(0).getType());
        assertTrue(notifs.get(0).getMessage().contains("Submit Project"));

        // Running inspection again should be blocked by 2-hour cooldown
        proactiveService.runProactiveInspection();
        long overdueNotifCount = notificationService.getAllNotifications()
                .stream().filter(n -> "OVERDUE".equals(n.getType())).count();
        assertEquals(1, overdueNotifCount);
    }
}
