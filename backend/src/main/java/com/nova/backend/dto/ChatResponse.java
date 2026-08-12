package com.nova.backend.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Response DTO returned to the React frontend.
 *
 * Stage 3:
 *   steps — list of executed multi-step results ({tool, arguments, success, result, error})
 *   requiresConfirmation — true when an action in the plan requires confirmation (e.g. lock_laptop)
 */
public class ChatResponse {

    private String response;
    private String toolUsed;

    /** True when NOVA injected stored memories into the AI request */
    private boolean memoryUsed = false;

    /** True when plan requires explicit user confirmation before executing */
    private boolean requiresConfirmation = false;

    /** Stage 3: Executed multi-step results for UI rendering */
    private List<Map<String, Object>> steps = new ArrayList<>();

    /** Stage 6: Source cards from web search results */
    private List<Map<String, String>> sources = new ArrayList<>();

    // ── Constructors ──────────────────────────────────────────────────────────

    public ChatResponse() {}

    public ChatResponse(String response) {
        this.response = response;
    }

    public ChatResponse(String response, String toolUsed) {
        this.response = response;
        this.toolUsed = toolUsed;
    }

    public ChatResponse(String response, String toolUsed, boolean memoryUsed) {
        this.response = response;
        this.toolUsed = toolUsed;
        this.memoryUsed = memoryUsed;
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }

    public String getToolUsed() { return toolUsed; }
    public void setToolUsed(String toolUsed) { this.toolUsed = toolUsed; }

    public boolean isMemoryUsed() { return memoryUsed; }
    public void setMemoryUsed(boolean memoryUsed) { this.memoryUsed = memoryUsed; }

    public boolean isRequiresConfirmation() { return requiresConfirmation; }
    public void setRequiresConfirmation(boolean requiresConfirmation) { this.requiresConfirmation = requiresConfirmation; }

    public List<Map<String, Object>> getSteps() { return steps; }
    public void setSteps(List<Map<String, Object>> steps) {
        this.steps = steps != null ? steps : new ArrayList<>();
    }

    public List<Map<String, String>> getSources() { return sources; }
    public void setSources(List<Map<String, String>> sources) {
        this.sources = sources != null ? sources : new ArrayList<>();
    }
}
