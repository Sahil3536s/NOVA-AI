package com.nova.backend.notification;

import com.nova.backend.android.AndroidCommand;
import com.nova.backend.android.AndroidConnectionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * NotificationItemService — Core notification logic for Stage 8.
 * Manages persistent notifications, unread count, read states, and Android companion pushes.
 */
@Service
public class NotificationItemService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationItemService.class);

    private final NotificationRepository repository;
    private final AndroidConnectionManager androidConnectionManager;

    public NotificationItemService(NotificationRepository repository, AndroidConnectionManager androidConnectionManager) {
        this.repository = repository;
        this.androidConnectionManager = androidConnectionManager;
    }

    @Transactional
    public NotificationItem createNotification(String title, String message, String type, Long relatedTaskId) {
        NotificationItem item = new NotificationItem(title, message, type, relatedTaskId);
        NotificationItem saved = repository.save(item);

        logger.info("\n==================================================");
        logger.info("NOVA NOTIFICATION CREATED");
        logger.info("==================================================");
        logger.info("ID:        {}", saved.getId());
        logger.info("Title:     {}", saved.getTitle());
        logger.info("Type:      {}", saved.getType());
        logger.info("Message:   {}", saved.getMessage());
        logger.info("Created:   {}", saved.getCreatedAt());
        logger.info("==================================================\n");

        // Deliver over WebSocket to Android Companion if connected
        if (androidConnectionManager.isConnected()) {
            try {
                AndroidCommand command = new AndroidCommand(
                        "show_notification",
                        Map.of(
                                "title", saved.getTitle(),
                                "message", saved.getMessage(),
                                "notificationId", saved.getId()
                        )
                );
                androidConnectionManager.sendCommand(command);
                logger.info("Dispatched notification WebSocket command to Android Companion: {}", saved.getTitle());
            } catch (Exception e) {
                logger.warn("WebSocket dispatch to Android failed: {}. Continuing with server record.", e.getMessage());
            }
        }

        return saved;
    }

    @Transactional(readOnly = true)
    public List<NotificationItem> getAllNotifications() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount() {
        return repository.countByReadFalse();
    }

    @Transactional
    public NotificationItem markAsRead(Long id) {
        NotificationItem item = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found with ID: " + id));

        item.setRead(true);
        return repository.save(item);
    }

    @Transactional
    public int markAllAsRead() {
        List<NotificationItem> unread = repository.findByReadFalse();
        unread.forEach(item -> item.setRead(true));
        repository.saveAll(unread);
        logger.info("Marked {} notifications as read", unread.size());
        return unread.size();
    }

    @Transactional
    public void deleteNotification(Long id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("Notification not found with ID: " + id);
        }
        repository.deleteById(id);
    }
}
