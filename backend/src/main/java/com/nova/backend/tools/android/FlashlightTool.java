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
 * Flashlight tool for NOVA Android Companion.
 * Controls the phone's camera torch API.
 */
@Component
public class FlashlightTool implements Tool {

    private final AndroidConnectionManager connectionManager;

    public FlashlightTool(AndroidConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public String getName() {
        return "flashlight";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> enabledProp = new HashMap<>();
        enabledProp.put("type", "boolean");
        enabledProp.put("description", "Set to true to turn on flashlight, false to turn off.");

        Map<String, Object> props = new HashMap<>();
        props.put("enabled", enabledProp);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", props);
        parameters.put("required", new String[]{"enabled"});

        return new ToolDefinition(
                getName(),
                "Turn the phone's flashlight on (true) or off (false).",
                parameters
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        if (arguments == null || !arguments.containsKey("enabled")) {
            return ToolResult.error(getName(), "Missing required parameter 'enabled'");
        }

        boolean enabled;
        try {
            enabled = Boolean.parseBoolean(arguments.get("enabled").toString().trim());
        } catch (Exception e) {
            return ToolResult.error(getName(), "Parameter 'enabled' must be boolean.");
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("enabled", enabled);

        AndroidCommand command = new AndroidCommand(getName(), payload, 15000);
        AndroidCommandResult androidResult = connectionManager.sendCommand(command);

        if (androidResult.isSuccess()) {
            return ToolResult.ok(getName(), androidResult.getMessage());
        } else {
            return ToolResult.error(getName(), androidResult.getMessage());
        }
    }
}
