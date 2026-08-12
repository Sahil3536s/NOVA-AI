package com.nova.backend.desktop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * DesktopController — REST endpoints for Windows Desktop Agent status & health check (Stage 1).
 *
 * Endpoints:
 * - GET  /api/desktop/status — Retrieves current desktop connection status & metadata.
 * - POST /api/desktop/ping   — Sends end-to-end ping to desktop agent and returns pong result.
 */
@RestController
@RequestMapping("/api/desktop")
public class DesktopController {

    private static final Logger logger = LoggerFactory.getLogger(DesktopController.class);

    private final DesktopConnectionManager connectionManager;

    public DesktopController(DesktopConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    /**
     * GET /api/desktop/status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("connected", connectionManager.isConnected());
        status.put("deviceName", connectionManager.getConnectedDeviceName());
        status.put("operatingSystem", connectionManager.getOperatingSystem());
        status.put("agentVersion", connectionManager.getAgentVersion());
        return ResponseEntity.ok(status);
    }

    /**
     * POST /api/desktop/ping — Triggers end-to-end ping to desktop agent
     */
    @PostMapping("/ping")
    public ResponseEntity<Map<String, Object>> pingDesktop() {
        logger.info("REST request to ping Desktop Agent");
        Map<String, Object> result = connectionManager.sendPing();
        return ResponseEntity.ok(result);
    }
}
