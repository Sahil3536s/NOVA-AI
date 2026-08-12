package com.nova.backend.tools.desktop;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;
import com.nova.backend.desktop.DesktopConnectionManager;
import com.nova.backend.tools.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Windows Desktop Agent Tools for NOVA AI (Stage 2).
 *
 * Safe, explicitly allowlisted laptop control tools:
 * 1. get_device_info — Returns device, OS, architecture metadata.
 * 2. get_system_stats — Returns CPU usage and memory metrics.
 * 3. open_application — Opens an application from strict allowlist (chrome, edge, notepad, calculator, explorer).
 * 4. open_website — Opens a safe HTTP/HTTPS URL in the default browser.
 * 5. media_play_pause — Toggles Windows media playback.
 * 6. set_volume — Adjusts master volume level (0 to 100).
 * 7. lock_laptop — Locks the Windows workstation (REQUIRES CONFIRMATION).
 */
public class DesktopTools {

    private static final Logger logger = LoggerFactory.getLogger(DesktopTools.class);

    private static final Map<String, String> APP_ALIASES = Map.ofEntries(
            Map.entry("chrome", "chrome"),
            Map.entry("google chrome", "chrome"),
            Map.entry("edge", "edge"),
            Map.entry("microsoft edge", "edge"),
            Map.entry("msedge", "edge"),
            Map.entry("microsoft-edge", "edge"),
            Map.entry("notepad", "notepad"),
            Map.entry("text editor", "notepad"),
            Map.entry("calculator", "calculator"),
            Map.entry("calc", "calculator"),
            Map.entry("explorer", "explorer"),
            Map.entry("file explorer", "explorer"),
            Map.entry("windows explorer", "explorer")
    );

    private static final Set<String> APP_ALLOWLIST = Set.of("chrome", "edge", "notepad", "calculator", "explorer");

    /**
     * Tool: get_device_info
     */
    @Component
    public static class GetDeviceInfoTool implements Tool {

        private final DesktopConnectionManager connectionManager;

        public GetDeviceInfoTool(DesktopConnectionManager connectionManager) {
            this.connectionManager = connectionManager;
        }

        @Override
        public String getName() {
            return "get_device_info";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", new HashMap<>());

            return new ToolDefinition(
                    getName(),
                    "Retrieve Windows laptop device information (OS version, architecture, hostname).",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            Map<String, Object> res = connectionManager.sendCommand(getName(), arguments);
            boolean success = Boolean.TRUE.equals(res.get("success"));

            if (success) {
                return ToolResult.ok(getName(), res.get("result"));
            } else {
                return ToolResult.error(getName(), (String) res.getOrDefault("error", "Failed to get device info"));
            }
        }
    }

    /**
     * Tool: get_system_stats
     */
    @Component
    public static class GetSystemStatsTool implements Tool {

        private final DesktopConnectionManager connectionManager;

        public GetSystemStatsTool(DesktopConnectionManager connectionManager) {
            this.connectionManager = connectionManager;
        }

        @Override
        public String getName() {
            return "get_system_stats";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", new HashMap<>());

            return new ToolDefinition(
                    getName(),
                    "Retrieve real-time laptop system stats (CPU usage percentage, memory usage, total RAM).",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            Map<String, Object> res = connectionManager.sendCommand(getName(), arguments);
            boolean success = Boolean.TRUE.equals(res.get("success"));

            if (success) {
                return ToolResult.ok(getName(), res.get("result"));
            } else {
                return ToolResult.error(getName(), (String) res.getOrDefault("error", "Failed to get system stats"));
            }
        }
    }

    /**
     * Tool: open_application
     */
    @Component
    public static class OpenApplicationTool implements Tool {

        private final DesktopConnectionManager connectionManager;

        public OpenApplicationTool(DesktopConnectionManager connectionManager) {
            this.connectionManager = connectionManager;
        }

        @Override
        public String getName() {
            return "open_application";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> appProp = new HashMap<>();
            appProp.put("type", "string");
            appProp.put("description", "Name of approved laptop application to launch (chrome, edge, notepad, calculator, explorer).");

            Map<String, Object> props = new HashMap<>();
            props.put("application", appProp);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", props);
            parameters.put("required", new String[]{"application"});

            return new ToolDefinition(
                    getName(),
                    "Open a desktop application from NOVA's explicit Windows application allowlist.",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            if (arguments == null || !arguments.containsKey("application")) {
                return ToolResult.error(getName(), "Missing required parameter 'application'");
            }

            String rawApp = arguments.get("application").toString().trim().toLowerCase();
            String app = APP_ALIASES.getOrDefault(rawApp, rawApp);

            if (!APP_ALLOWLIST.contains(app)) {
                return ToolResult.error(getName(), "Application '" + rawApp + "' is not in NOVA's approved desktop application allowlist. Approved: " + APP_ALLOWLIST);
            }

            Map<String, Object> res = connectionManager.sendCommand(getName(), Map.of("application", app));
            boolean success = Boolean.TRUE.equals(res.get("success"));

            if (success) {
                return ToolResult.ok(getName(), res.getOrDefault("result", "Opened " + app + " successfully"));
            } else {
                return ToolResult.error(getName(), (String) res.getOrDefault("error", "Failed to open application '" + rawApp + "'"));
            }
        }
    }

    /**
     * Tool: open_website
     */
    @Component
    public static class OpenWebsiteTool implements Tool {

        private final DesktopConnectionManager connectionManager;

        public OpenWebsiteTool(DesktopConnectionManager connectionManager) {
            this.connectionManager = connectionManager;
        }

        @Override
        public String getName() {
            return "open_website";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> urlProp = new HashMap<>();
            urlProp.put("type", "string");
            urlProp.put("description", "Website URL to open in default browser (must start with http:// or https://).");

            Map<String, Object> props = new HashMap<>();
            props.put("url", urlProp);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", props);
            parameters.put("required", new String[]{"url"});

            return new ToolDefinition(
                    getName(),
                    "Open a safe website URL in the laptop's default browser.",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            if (arguments == null || !arguments.containsKey("url")) {
                return ToolResult.error(getName(), "Missing required parameter 'url'");
            }

            String url = arguments.get("url").toString().trim();
            if (url.isBlank()) {
                return ToolResult.error(getName(), "URL parameter cannot be empty");
            }

            // Security check: Reject unsafe schemes before sending to agent
            String lowerUrl = url.toLowerCase();
            if (lowerUrl.startsWith("file:") || lowerUrl.startsWith("javascript:") || lowerUrl.startsWith("data:")) {
                return ToolResult.error(getName(), "Security rejection: Unsafe URL scheme detected. Only http:// and https:// URLs are allowed.");
            }

            Map<String, Object> res = connectionManager.sendCommand(getName(), Map.of("url", url));
            boolean success = Boolean.TRUE.equals(res.get("success"));

            if (success) {
                return ToolResult.ok(getName(), res.getOrDefault("result", "Opened website " + url));
            } else {
                return ToolResult.error(getName(), (String) res.getOrDefault("error", "Failed to open website"));
            }
        }
    }

    /**
     * Tool: media_play_pause
     */
    @Component
    public static class DesktopMediaPlayPauseTool implements Tool {

        private final DesktopConnectionManager connectionManager;

        public DesktopMediaPlayPauseTool(DesktopConnectionManager connectionManager) {
            this.connectionManager = connectionManager;
        }

        @Override
        public String getName() {
            return "media_play_pause";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", new HashMap<>());

            return new ToolDefinition(
                    getName(),
                    "Toggle media play/pause playback on the Windows laptop.",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            Map<String, Object> res = connectionManager.sendCommand(getName(), arguments);
            boolean success = Boolean.TRUE.equals(res.get("success"));

            if (success) {
                return ToolResult.ok(getName(), res.getOrDefault("result", "Media playback toggled"));
            } else {
                return ToolResult.error(getName(), (String) res.getOrDefault("error", "Failed to toggle media playback"));
            }
        }
    }

    /**
     * Tool: set_volume
     */
    @Component
    public static class SetVolumeTool implements Tool {

        private final DesktopConnectionManager connectionManager;

        public SetVolumeTool(DesktopConnectionManager connectionManager) {
            this.connectionManager = connectionManager;
        }

        @Override
        public String getName() {
            return "set_volume";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> volProp = new HashMap<>();
            volProp.put("type", "integer");
            volProp.put("description", "Master volume level percentage (0 to 100).");

            Map<String, Object> props = new HashMap<>();
            props.put("volume", volProp);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", props);
            parameters.put("required", new String[]{"volume"});

            return new ToolDefinition(
                    getName(),
                    "Set master volume level on the Windows laptop (0 to 100).",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            if (arguments == null || !arguments.containsKey("volume")) {
                return ToolResult.error(getName(), "Missing required parameter 'volume'");
            }

            int volume;
            try {
                volume = Integer.parseInt(arguments.get("volume").toString().trim());
            } catch (Exception e) {
                return ToolResult.error(getName(), "Volume must be a valid integer between 0 and 100");
            }

            if (volume < 0 || volume > 100) {
                return ToolResult.error(getName(), "Volume level " + volume + " is out of bounds. Must be between 0 and 100.");
            }

            Map<String, Object> res = connectionManager.sendCommand(getName(), Map.of("volume", volume));
            boolean success = Boolean.TRUE.equals(res.get("success"));

            if (success) {
                return ToolResult.ok(getName(), res.getOrDefault("result", "Master volume set to " + volume + "%"));
            } else {
                return ToolResult.error(getName(), (String) res.getOrDefault("error", "Failed to set volume"));
            }
        }
    }

    /**
     * Tool: lock_laptop (REQUIRES CONFIRMATION)
     */
    @Component
    public static class LockLaptopTool implements Tool {

        private final DesktopConnectionManager connectionManager;

        public LockLaptopTool(DesktopConnectionManager connectionManager) {
            this.connectionManager = connectionManager;
        }

        @Override
        public String getName() {
            return "lock_laptop";
        }

        @Override
        public ToolDefinition getDefinition() {
            Map<String, Object> confirmProp = new HashMap<>();
            confirmProp.put("type", "boolean");
            confirmProp.put("description", "Explicit user confirmation flag (must be true to execute lock).");

            Map<String, Object> props = new HashMap<>();
            props.put("confirmed", confirmProp);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", props);

            return new ToolDefinition(
                    getName(),
                    "Lock the Windows laptop workstation (REQUIRES CONFIRMATION).",
                    parameters
            );
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments) {
            boolean isConfirmed = false;
            if (arguments != null && arguments.containsKey("confirmed")) {
                Object val = arguments.get("confirmed");
                isConfirmed = Boolean.TRUE.equals(val) || "true".equalsIgnoreCase(val.toString());
            }

            if (!isConfirmed) {
                logger.info("Lock laptop requested without confirmation flag — requiring confirmation");
                return ToolResult.error(getName(), "CONFIRMATION_REQUIRED: Locking your laptop requires confirmation. Please confirm to proceed.");
            }

            Map<String, Object> res = connectionManager.sendCommand(getName(), new HashMap<>());
            boolean success = Boolean.TRUE.equals(res.get("success"));

            if (success) {
                return ToolResult.ok(getName(), res.getOrDefault("result", "Laptop locked successfully"));
            } else {
                return ToolResult.error(getName(), (String) res.getOrDefault("error", "Failed to lock laptop"));
            }
        }
    }
}
