package com.nova.backend.memory.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Memory entity — a single persistent fact NOVA remembers about the user.
 *
 * Stored in: backend/data/nova_memory.db (SQLite)
 *
 * Fields:
 *   type        — Category of the memory (PREFERENCE, PERSONAL, PROJECT, CONVERSATION)
 *   key         — Short deduplication key (e.g. "programming_language", "user_name")
 *   value       — The actual fact text (e.g. "Java")
 *   importance  — Priority 1 (low) to 5 (critical). Higher = retrieved first.
 *   createdAt   — When this memory was first created
 *   updatedAt   — When this memory was last updated
 */
@Entity
@Table(name = "memory")
public class Memory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemoryType type;

    /**
     * Short normalized key used for deduplication.
     * Example: "programming_language", "user_name", "project_name"
     * Max 100 chars.
     */
    @Column(nullable = false, length = 100)
    private String key;

    /**
     * The actual memory value. Can be a longer sentence.
     * Example: "User prefers Java for backend development"
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String value;

    /**
     * Importance level 1–5:
     *   1 = low (general trivia)
     *   2 = normal (default)
     *   3 = important
     *   4 = very important
     *   5 = critical (e.g. user's name)
     */
    @Column(nullable = false)
    private Integer importance = 2;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // ── Lifecycle callbacks ──────────────────────────────────

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ── Constructors ─────────────────────────────────────────

    public Memory() {}

    public Memory(MemoryType type, String key, String value, Integer importance) {
        this.type = type;
        this.key = key;
        this.value = value;
        this.importance = (importance != null) ? importance : 2;
    }

    // ── Getters & Setters ────────────────────────────────────

    public Long getId() { return id; }

    public MemoryType getType() { return type; }
    public void setType(MemoryType type) { this.type = type; }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public Integer getImportance() { return importance; }
    public void setImportance(Integer importance) { this.importance = importance; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
