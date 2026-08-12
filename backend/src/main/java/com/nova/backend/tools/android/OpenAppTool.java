package com.nova.backend.tools.android;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;
import com.nova.backend.android.AndroidCommand;
import com.nova.backend.android.AndroidCommandResult;
import com.nova.backend.android.AndroidConnectionManager;
import com.nova.backend.security.AndroidToolAllowlist;
import com.nova.backend.tools.Tool;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Open App tool for NOVA Android Companion.
 * Launches an application from NOVA's approved Android application allowlist.
 */
@Component
public class OpenAppTool implements Tool {

    private final AndroidConnectionManager connectionManager;
    private final AndroidToolAllowlist allowlist;

    public OpenAppTool(AndroidConnectionManager connectionManager, AndroidToolAllowlist allowlist) {
        this.connectionManager = connectionManager;
        this.allowlist = allowlist;
    }

    @Override
    public String getName() {
        return "open_app";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> packageProp = new HashMap<>();
        packageProp.put("type", "string");
        packageProp.put("description", "Application package name or approved app name (e.g. YouTube, Chrome, Calculator, Clock, Spotify).");

        Map<String, Object> props = new HashMap<>();
        props.put("package", packageProp);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", props);
        parameters.put("required", new String[]{"package"});

        return new ToolDefinition(
                getName(),
                "Open an application from NOVA's approved Android application allowlist.",
                parameters
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        if (arguments == null || !arguments.containsKey("package")) {
            return ToolResult.error(getName(), "Missing required parameter 'package'");
        }

        String target = arguments.get("package").toString().trim();
        String resolvedPackage = allowlist.resolvePackageName(target);

        if (!allowlist.isPackageAllowed(resolvedPackage)) {
            return ToolResult.error(getName(), "That application ('" + target + "') is not available through NOVA's approved application controls.");
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("package", resolvedPackage);

        AndroidCommand command = new AndroidCommand(getName(), payload, 15000);
        AndroidCommandResult androidResult = connectionManager.sendCommand(command);

        if (androidResult.isSuccess()) {
            return ToolResult.ok(getName(), androidResult.getMessage());
        } else {
            return ToolResult.error(getName(), androidResult.getMessage());
        }
    }
}
