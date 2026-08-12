package com.nova.backend.agent;

/**
 * Result returned by the ToolExecutor after executing a safe tool.
 */
public class ToolResult {

    private String tool;
    private boolean success;
    private Object result;
    private String error;

    public ToolResult() {}

    public ToolResult(String tool, boolean success, Object result, String error) {
        this.tool = tool;
        this.success = success;
        this.result = result;
        this.error = error;
    }

    public static ToolResult ok(String tool, Object result) {
        return new ToolResult(tool, true, result, null);
    }

    public static ToolResult error(String tool, String errorMessage) {
        return new ToolResult(tool, false, null, errorMessage);
    }

    public String getTool() {
        return tool;
    }

    public void setTool(String tool) {
        this.tool = tool;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public Object getResult() {
        return result;
    }

    public void setResult(Object result) {
        this.result = result;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
