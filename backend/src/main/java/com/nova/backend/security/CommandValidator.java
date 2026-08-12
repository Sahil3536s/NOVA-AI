package com.nova.backend.security;

import com.nova.backend.android.AndroidCommand;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Validates all Android commands before transmission over WebSocket or execution.
 *
 * Security Guarantee:
 * - Commands with expired timestamps are rejected.
 * - Volume levels outside 0-100 are rejected.
 * - Apps not in AndroidToolAllowlist are rejected.
 * - Shell commands, script injection, or arbitrary actions are rejected.
 */
@Component
public class CommandValidator {

    private final AndroidToolAllowlist allowlist;

    public CommandValidator(AndroidToolAllowlist allowlist) {
        this.allowlist = allowlist;
    }

    /**
     * Validates an AndroidCommand object.
     *
     * @param command AndroidCommand to validate
     * @return ValidationResult containing status and reason
     */
    public ValidationResult validate(AndroidCommand command) {
        if (command == null) {
            return ValidationResult.invalid("Command cannot be null");
        }

        if (command.getId() == null || command.getId().isBlank()) {
            return ValidationResult.invalid("Command ID is missing");
        }

        // Check command expiration
        long now = System.currentTimeMillis();
        if (command.getExpiresAt() > 0 && now > command.getExpiresAt()) {
            return ValidationResult.invalid("Command has expired");
        }

        String tool = command.getTool();
        if (tool == null || tool.isBlank()) {
            return ValidationResult.invalid("Tool name is missing");
        }

        Map<String, Object> args = command.getArguments();

        switch (tool.trim()) {
            case "open_app":
                return validateOpenApp(args);

            case "set_media_volume":
                return validateMediaVolume(args);

            case "media_play_pause":
                return validateMediaPlayPause(args);

            case "flashlight":
                return validateFlashlight(args);

            case "show_notification":
            case "notification":
                return validateNotification(args);

            default:
                return ValidationResult.invalid("Tool '" + tool + "' is not a registered Android tool");
        }
    }

    private ValidationResult validateNotification(Map<String, Object> args) {
        if (args == null || (!args.containsKey("title") && !args.containsKey("message"))) {
            return ValidationResult.invalid("Missing required notification content (title or message)");
        }
        return ValidationResult.valid();
    }

    private ValidationResult validateOpenApp(Map<String, Object> args) {
        if (args == null || !args.containsKey("package")) {
            return ValidationResult.invalid("Missing required argument 'package'");
        }
        Object pkgObj = args.get("package");
        if (pkgObj == null || pkgObj.toString().trim().isEmpty()) {
            return ValidationResult.invalid("Package argument cannot be empty");
        }

        String pkg = pkgObj.toString().trim();
        if (!allowlist.isPackageAllowed(pkg)) {
            return ValidationResult.invalid("Application '" + pkg + "' is not in NOVA's approved application allowlist");
        }

        return ValidationResult.valid();
    }

    private ValidationResult validateMediaVolume(Map<String, Object> args) {
        if (args == null || !args.containsKey("level")) {
            return ValidationResult.invalid("Missing required argument 'level'");
        }

        Object levelObj = args.get("level");
        try {
            int level = Integer.parseInt(levelObj.toString().trim());
            if (level < 0 || level > 100) {
                return ValidationResult.invalid("Volume level must be between 0 and 100");
            }
        } catch (NumberFormatException e) {
            return ValidationResult.invalid("Volume level must be a valid integer between 0 and 100");
        }

        return ValidationResult.valid();
    }

    private ValidationResult validateMediaPlayPause(Map<String, Object> args) {
        if (args == null || !args.containsKey("action")) {
            return ValidationResult.invalid("Missing required argument 'action'");
        }

        Object actionObj = args.get("action");
        if (actionObj == null) {
            return ValidationResult.invalid("Action argument cannot be null");
        }

        String action = actionObj.toString().trim().toLowerCase();
        if (!"play".equals(action) && !"pause".equals(action)) {
            return ValidationResult.invalid("Media action must be either 'play' or 'pause'");
        }

        return ValidationResult.valid();
    }

    private ValidationResult validateFlashlight(Map<String, Object> args) {
        if (args == null || !args.containsKey("enabled")) {
            return ValidationResult.invalid("Missing required argument 'enabled'");
        }

        Object enabledObj = args.get("enabled");
        if (enabledObj == null) {
            return ValidationResult.invalid("Enabled argument cannot be null");
        }

        String str = enabledObj.toString().trim().toLowerCase();
        if (!"true".equals(str) && !"false".equals(str)) {
            return ValidationResult.invalid("Flashlight argument 'enabled' must be boolean (true or false)");
        }

        return ValidationResult.valid();
    }

    public static class ValidationResult {
        private final boolean valid;
        private final String message;

        private ValidationResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }

        public static ValidationResult valid() {
            return new ValidationResult(true, "OK");
        }

        public static ValidationResult invalid(String message) {
            return new ValidationResult(false, message);
        }

        public boolean isValid() {
            return valid;
        }

        public String getMessage() {
            return message;
        }
    }
}
