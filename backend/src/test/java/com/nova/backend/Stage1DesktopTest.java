package com.nova.backend;

import com.nova.backend.desktop.DesktopConnectionManager;
import com.nova.backend.desktop.DesktopController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage 1 — Windows Desktop Agent Integration Tests
 */
@SpringBootTest
public class Stage1DesktopTest {

    @Autowired
    private DesktopConnectionManager connectionManager;

    @Autowired
    private DesktopController desktopController;

    // ── Test 1: DesktopConnectionManager initial disconnected state ──────────
    @Test
    void testInitialDisconnectedState() {
        assertFalse(connectionManager.isConnected());
        assertEquals("Disconnected", connectionManager.getConnectedDeviceName());
        assertEquals("N/A", connectionManager.getOperatingSystem());
        assertEquals("N/A", connectionManager.getAgentVersion());
    }

    // ── Test 2: DesktopController Status Endpoint ─────────────────────────────
    @Test
    void testDesktopStatusEndpoint() {
        ResponseEntity<Map<String, Object>> response = desktopController.getStatus();
        assertTrue(response.getStatusCode().is2xxSuccessful());
        assertNotNull(response.getBody());

        Map<String, Object> body = response.getBody();
        assertEquals(false, body.get("connected"));
        assertEquals("Disconnected", body.get("deviceName"));
        assertEquals("N/A", body.get("operatingSystem"));
        assertEquals("N/A", body.get("agentVersion"));
    }

    // ── Test 3: Ping Endpoint Returns Disconnected Message When Down ───────────
    @Test
    void testPingDisconnectedAgent() {
        ResponseEntity<Map<String, Object>> response = desktopController.pingDesktop();
        assertTrue(response.getStatusCode().is2xxSuccessful());
        assertNotNull(response.getBody());

        Map<String, Object> body = response.getBody();
        assertEquals(false, body.get("success"));
        assertNotNull(body.get("message"));
        assertTrue(body.get("message").toString().toLowerCase().contains("disconnected"));
    }
}
