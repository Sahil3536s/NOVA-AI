package com.nova.backend;

import com.nova.backend.android.AndroidCommand;
import com.nova.backend.android.AndroidCommandResult;
import com.nova.backend.android.AndroidConnectionManager;
import com.nova.backend.security.AndroidToolAllowlist;
import com.nova.backend.security.CommandValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Automated Unit Test Suite for Stage 4 Android Companion security and command validation.
 */
public class Stage4AndroidTest {

    private AndroidToolAllowlist allowlist;
    private CommandValidator validator;
    private AndroidConnectionManager connectionManager;

    @BeforeEach
    void setUp() {
        allowlist = new AndroidToolAllowlist();
        validator = new CommandValidator(allowlist);
        connectionManager = new AndroidConnectionManager(validator);
    }

    @Test
    void testAllowlistPackageFiltering() {
        assertTrue(allowlist.isPackageAllowed("com.google.android.youtube"));
        assertTrue(allowlist.isPackageAllowed("YouTube"));
        assertTrue(allowlist.isPackageAllowed("com.android.chrome"));
        assertTrue(allowlist.isPackageAllowed("Spotify"));

        // Unapproved application rejection
        assertFalse(allowlist.isPackageAllowed("com.unapproved.malicious"));
        assertFalse(allowlist.isPackageAllowed("random_app"));
    }

    @Test
    void testVolumeCommandValidation() {
        Map<String, Object> validArgs = new HashMap<>();
        validArgs.put("level", 50);
        AndroidCommand validCmd = new AndroidCommand("set_media_volume", validArgs, 15000);
        assertTrue(validator.validate(validCmd).isValid());

        Map<String, Object> invalidArgs = new HashMap<>();
        invalidArgs.put("level", 150);
        AndroidCommand invalidCmd = new AndroidCommand("set_media_volume", invalidArgs, 15000);
        assertFalse(validator.validate(invalidCmd).isValid());
    }

    @Test
    void testCommandExpirationValidation() throws InterruptedException {
        Map<String, Object> args = new HashMap<>();
        args.put("enabled", true);
        // Expiration of 10ms
        AndroidCommand shortLivedCmd = new AndroidCommand("flashlight", args, 10);

        Thread.sleep(30);

        CommandValidator.ValidationResult result = validator.validate(shortLivedCmd);
        assertFalse(result.isValid());
        assertTrue(result.getMessage().contains("expired"));
    }

    @Test
    void testDisconnectedDeviceRejection() {
        Map<String, Object> args = new HashMap<>();
        args.put("package", "com.google.android.youtube");
        AndroidCommand cmd = new AndroidCommand("open_app", args, 15000);

        AndroidCommandResult result = connectionManager.sendCommand(cmd);
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("disconnected"));
    }
}
