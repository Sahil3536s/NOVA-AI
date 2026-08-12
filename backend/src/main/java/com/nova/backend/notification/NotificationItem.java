package com.nova.backend.notification;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * NotificationItem — Entity for system and proactive notifications in NOVA (Stage 8).
 * Persisted in SQLite (notifications table).
 */
@Entity
@Table(name = "notifications")
public class NotificationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(nullable = false)
    private String type = "REMINDER"; // REMINDER, PRE_REMINDER, OVERDUE, DAILY_SUMMARY, SYSTEM

    @Column(nullable = false)
    private boolean read = false;

    private Long relatedTaskId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public NotificationItem() {}

    public NotificationItem(String title, String message, String type, Long relatedTaskId) {
        this.title = title;
        this.message = message;
        this.type = type != null ? type : "REMINDER";
        this.relatedTaskId = relatedTaskId;
        this.read = false;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.type == null) this.type = "REMINDER";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }

    public Long getRelatedTaskId() { return relatedTaskId; }
    public void setRelatedTaskId(Long relatedTaskId) { this.relatedTaskId = relatedTaskId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
