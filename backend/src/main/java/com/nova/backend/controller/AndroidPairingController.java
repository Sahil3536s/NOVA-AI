package com.nova.backend.controller;

import com.nova.backend.android.AndroidConnectionManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST Controller for Android Companion pairing and status monitoring.
 */
@RestController
@RequestMapping("/api/android")
public class AndroidPairingController {

    private final AndroidConnectionManager connectionManager;

    public AndroidPairingController(AndroidConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    /**
     * @return Current Android device connection status and pairing code
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("connected", connectionManager.isConnected());
        status.put("deviceName", connectionManager.getConnectedDeviceName());
        status.put("pairingCode", connectionManager.getActivePairingCode());
        return ResponseEntity.ok(status);
    }

    /**
     * Verifies pairing code entered by user in React frontend.
     */
    @PostMapping("/pair")
    public ResponseEntity<Map<String, Object>> pairDevice(@RequestBody Map<String, String> request) {
        String code = request.get("pairingCode");
        boolean success = connectionManager.pairDevice(code);

        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        response.put("message", success ? "Android Companion paired successfully" : "Invalid pairing code");
        response.put("connected", connectionManager.isConnected());
        response.put("deviceName", connectionManager.getConnectedDeviceName());

        return ResponseEntity.ok(response);
    }

    /**
     * Disconnects the active Android Companion.
     */
    @PostMapping("/disconnect")
    public ResponseEntity<Map<String, Object>> disconnectDevice() {
        connectionManager.disconnectDevice();
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Android Companion disconnected");
        response.put("connected", false);
        return ResponseEntity.ok(response);
    }
}
