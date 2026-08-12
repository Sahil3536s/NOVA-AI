package com.nova.backend.android;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Structured JSON Command sent to the Android Companion app.
 *
 * Every command contains a unique ID, tool name, argument map, creation timestamp,
 * and a short expiration timestamp (TTL).
 */
public class AndroidCommand {

    private String id;
    private String tool;
    private Map<String, Object> arguments = new HashMap<>();
    private long createdAt;
    private long expiresAt;

    public AndroidCommand() {}

    public AndroidCommand(String tool, Map<String, Object> arguments) {
        this(tool, arguments, 15000L);
    }

    public AndroidCommand(String tool, Map<String, Object> arguments, long ttlMillis) {
        this.id = "cmd-" + UUID.randomUUID().toString().substring(0, 8);
        this.tool = tool;
        if (arguments != null) {
            this.arguments = arguments;
        }
        this.createdAt = System.currentTimeMillis();
        this.expiresAt = this.createdAt + (ttlMillis > 0 ? ttlMillis : 15000); // Default 15s expiration
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTool() {
        return tool;
    }

    public void setTool(String tool) {
        this.tool = tool;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }

    public void setArguments(Map<String, Object> arguments) {
        this.arguments = arguments != null ? arguments : new HashMap<>();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(long expiresAt) {
        this.expiresAt = expiresAt;
    }
}
