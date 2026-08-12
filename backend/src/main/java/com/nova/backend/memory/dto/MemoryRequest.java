package com.nova.backend.memory.dto;

import com.nova.backend.memory.entity.MemoryType;
import jakarta.validation.constraints.*;

/**
 * DTO for creating or updating a memory entry via the REST API.
 */
public class MemoryRequest {

    @NotNull(message = "Memory type is required")
    private MemoryType type;

    @NotBlank(message = "Memory key is required")
    @Size(max = 100, message = "Key must be at most 100 characters")
    private String key;

    @NotBlank(message = "Memory value is required")
    @Size(max = 2000, message = "Value must be at most 2000 characters")
    private String value;

    @Min(value = 1, message = "Importance must be between 1 and 5")
    @Max(value = 5, message = "Importance must be between 1 and 5")
    private Integer importance = 2;

    // ── Constructors ─────────────────────────────────────────

    public MemoryRequest() {}

    public MemoryRequest(MemoryType type, String key, String value, Integer importance) {
        this.type = type;
        this.key = key;
        this.value = value;
        this.importance = importance;
    }

    // ── Getters & Setters ────────────────────────────────────

    public MemoryType getType() { return type; }
    public void setType(MemoryType type) { this.type = type; }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public Integer getImportance() { return importance; }
    public void setImportance(Integer importance) { this.importance = importance; }
}
