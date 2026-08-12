package com.nova.backend.android;

/**
 * Result returned by the Android Companion application after executing an Android command.
 */
public class AndroidCommandResult {

    private String id;
    private boolean success;
    private String tool;
    private String message;

    public AndroidCommandResult() {}

    public AndroidCommandResult(String id, boolean success, String tool, String message) {
        this.id = id;
        this.success = success;
        this.tool = tool;
        this.message = message;
    }

    public static AndroidCommandResult ok(String id, String tool, String message) {
        return new AndroidCommandResult(id, true, tool, message);
    }

    public static AndroidCommandResult error(String id, String tool, String message) {
        return new AndroidCommandResult(id, false, tool, message);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getTool() {
        return tool;
    }

    public void setTool(String tool) {
        this.tool = tool;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
