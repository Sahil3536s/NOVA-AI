package com.nova.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for the /api/chat endpoint.
 */
public class ChatRequest {

    @NotBlank(message = "Message cannot be empty")
    @Size(max = 10000, message = "Message is too long (max 10000 characters)")
    private String message;

    /** Explicit confirmation flag for sensitive tools / plans (e.g. lock_laptop) */
    private boolean confirmed = false;

    // Default constructor (required for JSON deserialization)
    public ChatRequest() {}

    public ChatRequest(String message) {
        this.message = message;
    }

    public ChatRequest(String message, boolean confirmed) {
        this.message = message;
        this.confirmed = confirmed;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public void setConfirmed(boolean confirmed) {
        this.confirmed = confirmed;
    }
}
