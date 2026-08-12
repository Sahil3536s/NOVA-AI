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
 * Media Play/Pause tool for NOVA Android Companion.
 */
@Component
public class MediaPlayPauseTool implements Tool {

    private final AndroidConnectionManager connectionManager;

    public MediaPlayPauseTool(AndroidConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public String getName() {
        return "media_play_pause";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> actionProp = new HashMap<>();
        actionProp.put("type", "string");
        actionProp.put("description", "Media control action ('play' or 'pause').");

        Map<String, Object> props = new HashMap<>();
        props.put("action", actionProp);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", props);
        parameters.put("required", new String[]{"action"});

        return new ToolDefinition(
                getName(),
                "Control media playback on the phone ('play' or 'pause').",
                parameters
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        if (arguments == null || !arguments.containsKey("action")) {
            return ToolResult.error(getName(), "Missing required parameter 'action'");
        }

        String action = arguments.get("action").toString().trim().toLowerCase();
        if (!"play".equals(action) && !"pause".equals(action)) {
            return ToolResult.error(getName(), "Action must be either 'play' or 'pause'.");
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("action", action);

        AndroidCommand command = new AndroidCommand(getName(), payload, 15000);
        AndroidCommandResult androidResult = connectionManager.sendCommand(command);

        if (androidResult.isSuccess()) {
            return ToolResult.ok(getName(), androidResult.getMessage());
        } else {
            return ToolResult.error(getName(), androidResult.getMessage());
        }
    }
}
