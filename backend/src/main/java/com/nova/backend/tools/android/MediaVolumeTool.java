package com.nova.backend.tools.android;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;
import com.nova.backend.android.AndroidCommand;
import com.nova.backend.android.AndroidCommandResult;
import com.nova.backend.android.AndroidConnectionManager;
import com.nova.backend.tools.Tool;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Media Volume tool for NOVA Android Companion.
 * Adjusts Android media volume (0 to 100).
 */
@Component
public class MediaVolumeTool implements Tool {

    private final AndroidConnectionManager connectionManager;

    public MediaVolumeTool(AndroidConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public String getName() {
        return "set_media_volume";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> levelProp = new HashMap<>();
        levelProp.put("type", "integer");
        levelProp.put("description", "Target media volume percentage level (0 to 100).");

        Map<String, Object> props = new HashMap<>();
        props.put("level", levelProp);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", props);
        parameters.put("required", new String[]{"level"});

        return new ToolDefinition(
                getName(),
                "Set the phone's media volume level (0 to 100).",
                parameters
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        if (arguments == null || !arguments.containsKey("level")) {
            return ToolResult.error(getName(), "Missing required parameter 'level'");
        }

        int level;
        try {
            level = Integer.parseInt(arguments.get("level").toString().trim());
            if (level < 0 || level > 100) {
                return ToolResult.error(getName(), "Volume level must be between 0 and 100.");
            }
        } catch (NumberFormatException e) {
            return ToolResult.error(getName(), "Invalid volume level format.");
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("level", level);

        AndroidCommand command = new AndroidCommand(getName(), payload, 15000);
        AndroidCommandResult androidResult = connectionManager.sendCommand(command);

        if (androidResult.isSuccess()) {
            return ToolResult.ok(getName(), androidResult.getMessage());
        } else {
            return ToolResult.error(getName(), androidResult.getMessage());
        }
    }
}
