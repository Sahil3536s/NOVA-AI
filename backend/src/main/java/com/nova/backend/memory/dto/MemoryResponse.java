package com.nova.backend.memory.dto;

import com.nova.backend.memory.entity.Memory;
import com.nova.backend.memory.entity.MemoryType;

import java.time.LocalDateTime;

/**
 * Read-only DTO returned by memory REST endpoints.
 * Never exposes the internal entity directly.
 */
public class MemoryResponse {

    private Long id;
    private MemoryType type;
    private String key;
    private String value;
    private Integer importance;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ── Factory ───────────────────────────────────────────────

    public static MemoryResponse from(Memory m) {
        MemoryResponse dto = new MemoryResponse();
        dto.id = m.getId();
        dto.type = m.getType();
        dto.key = m.getKey();
        dto.value = m.getValue();
        dto.importance = m.getImportance();
        dto.createdAt = m.getCreatedAt();
        dto.updatedAt = m.getUpdatedAt();
        return dto;
    }

    // ── Getters (no setters needed — read-only DTO) ──────────

    public Long getId() { return id; }
    public MemoryType getType() { return type; }
    public String getKey() { return key; }
    public String getValue() { return value; }
    public Integer getImportance() { return importance; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
