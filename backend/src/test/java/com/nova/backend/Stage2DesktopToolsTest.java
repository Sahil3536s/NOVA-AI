package com.nova.backend;

import com.nova.backend.agent.ToolResult;
import com.nova.backend.desktop.DesktopConnectionManager;
import com.nova.backend.tools.desktop.DesktopTools;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage 2 Desktop Tools Integration Tests
 */
@SpringBootTest
public class Stage2DesktopToolsTest {

    @Autowired
    private DesktopConnectionManager connectionManager;

    @Autowired
    private DesktopTools.GetDeviceInfoTool getDeviceInfoTool;

    @Autowired
    private DesktopTools.GetSystemStatsTool getSystemStatsTool;

    @Autowired
    private DesktopTools.OpenApplicationTool openAppTool;

    @Autowired
    private DesktopTools.OpenWebsiteTool openWebsiteTool;

    @Autowired
    private DesktopTools.DesktopMediaPlayPauseTool mediaTool;

    @Autowired
    private DesktopTools.SetVolumeTool volumeTool;

    @Autowired
    private DesktopTools.LockLaptopTool lockTool;

    @BeforeEach
    void setUp() {
        // Ensure clean state before each test
    }

    @AfterEach
    void tearDown() {
        connectionManager.disconnectDesktop();
    }

    // ── Test 1: Disconnected Agent returns clear error ────────────────────────
    @Test
    void testDisconnectedAgentReturnsError() {
        ToolResult result = getDeviceInfoTool.execute(Map.of());
        assertFalse(result.isSuccess());
        assertTrue(result.getError().toLowerCase().contains("disconnected"));
    }

    // ── Test 2: open_application rejects disallowed apps ──────────────────────
    @Test
    void testOpenApplicationRejectsDisallowedApps() {
        ToolResult result = openAppTool.execute(Map.of("application", "malicious_app.exe"));
        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("approved desktop application allowlist"));
    }

    // ── Test 3: open_website rejects dangerous schemes ────────────────────────
    @Test
    void testOpenWebsiteRejectsUnsafeSchemes() {
        ToolResult fileResult = openWebsiteTool.execute(Map.of("url", "file:///C:/Windows/System32"));
        assertFalse(fileResult.isSuccess());
        assertTrue(fileResult.getError().contains("Unsafe URL scheme"));

        ToolResult jsResult = openWebsiteTool.execute(Map.of("url", "javascript:alert(1)"));
        assertFalse(jsResult.isSuccess());
        assertTrue(jsResult.getError().contains("Unsafe URL scheme"));
    }

    // ── Test 4: set_volume validates bounds (0-100) ───────────────────────────
    @Test
    void testSetVolumeBoundsValidation() {
        ToolResult highResult = volumeTool.execute(Map.of("volume", 150));
        assertFalse(highResult.isSuccess());
        assertTrue(highResult.getError().contains("out of bounds"));

        ToolResult lowResult = volumeTool.execute(Map.of("volume", -10));
        assertFalse(lowResult.isSuccess());
        assertTrue(lowResult.getError().contains("out of bounds"));

        ToolResult invalidResult = volumeTool.execute(Map.of("volume", "abc"));
        assertFalse(invalidResult.isSuccess());
        assertTrue(invalidResult.getError().contains("valid integer"));
    }

    // ── Test 5: lock_laptop requires confirmation when unconfirmed ───────────
    @Test
    void testLockLaptopRequiresConfirmation() {
        ToolResult unconfirmedResult = lockTool.execute(Map.of());
        assertFalse(unconfirmedResult.isSuccess());
        assertTrue(unconfirmedResult.getError().contains("CONFIRMATION_REQUIRED"));

        ToolResult falseConfirmResult = lockTool.execute(Map.of("confirmed", false));
        assertFalse(falseConfirmResult.isSuccess());
        assertTrue(falseConfirmResult.getError().contains("CONFIRMATION_REQUIRED"));
    }

}
