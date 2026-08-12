package com.nova.backend.android;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nova.backend.security.CommandValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.*;

/**
 * AndroidConnectionManager — Manages persistent WebSocket connection with NOVA Companion app.
 *
 * Responsibilities:
 * 1. Authenticates & pairs Android Companion via 6-digit pairing code.
 * 2. Tracks connection status (isConnected, connectedDeviceName).
 * 3. Delivers validated AndroidCommand over WebSocket with 15-second timeout.
 * 4. Receives AndroidCommandResult from companion.
 * 5. Rejects staled / expired commands or disconnected requests instantly.
 */
@Component
public class AndroidConnectionManager extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(AndroidConnectionManager.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CommandValidator commandValidator;

    private WebSocketSession activeSession;
    private String connectedDeviceName = "Unknown Device";
    private String activePairingCode = null;
    private boolean isPaired = false;

    // Track pending async response futures keyed by command ID
    private final Map<String, CompletableFuture<AndroidCommandResult>> pendingCommands = new ConcurrentHashMap<>();

    public AndroidConnectionManager(CommandValidator commandValidator) {
        this.commandValidator = commandValidator;
        // Generate initial random 6-digit pairing code
        generateNewPairingCode();
    }

    public synchronized String generateNewPairingCode() {
        int code = 100000 + ThreadLocalRandom.current().nextInt(900000);
        this.activePairingCode = String.valueOf(code);
        logger.info("Generated new NOVA Android Pairing Code: {}", this.activePairingCode);
        return this.activePairingCode;
    }

    public String getActivePairingCode() {
        return activePairingCode;
    }

    public boolean isConnected() {
        return activeSession != null && activeSession.isOpen() && isPaired;
    }

    public String getConnectedDeviceName() {
        return isConnected() ? connectedDeviceName : "Disconnected";
    }

    public synchronized boolean pairDevice(String enteredCode) {
        if (enteredCode == null || activePairingCode == null) return false;

        if (enteredCode.trim().equalsIgnoreCase(activePairingCode.trim())) {
            this.isPaired = true;
            logger.info("Android Device successfully paired with code: {}", enteredCode);
            return true;
        }

        logger.warn("Invalid pairing code attempt: '{}'", enteredCode);
        return false;
    }

    public void disconnectDevice() {
        if (activeSession != null && activeSession.isOpen()) {
            try {
                activeSession.close(CloseStatus.NORMAL);
            } catch (IOException ignored) {}
        }
        this.activeSession = null;
        this.isPaired = false;
        this.connectedDeviceName = "Disconnected";
        logger.info("Android Companion disconnected");
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        logger.info("WebSocket connection established from: {}", session.getRemoteAddress());
        this.activeSession = session;
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        logger.info("Received WebSocket message from Android: {}", payload);

        try {
            Map<?, ?> json = objectMapper.readValue(payload, Map.class);

            // Handle Pairing Handshake
            if (json.containsKey("type") && "PAIR_HANDSHAKE".equals(json.get("type"))) {
                String code = (String) json.get("pairingCode");
                String device = (String) json.get("deviceName");
                if (device != null) {
                    this.connectedDeviceName = device;
                }

                if (pairDevice(code)) {
                    sendJson(session, Map.of("type", "PAIR_RESULT", "success", true, "message", "Paired successfully"));
                } else {
                    sendJson(session, Map.of("type", "PAIR_RESULT", "success", false, "message", "Invalid pairing code"));
                }
                return;
            }

            // Handle Command Execution Response from Android Companion
            if (json.containsKey("id") && json.containsKey("success")) {
                AndroidCommandResult result = objectMapper.readValue(payload, AndroidCommandResult.class);
                CompletableFuture<AndroidCommandResult> future = pendingCommands.remove(result.getId());
                if (future != null) {
                    future.complete(result);
                }
            }

        } catch (Exception e) {
            logger.error("Error parsing WebSocket message from Android: {}", e.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        logger.info("WebSocket connection closed: {}", status.getReason());
        if (this.activeSession == session) {
            this.activeSession = null;
            this.isPaired = false;
            this.connectedDeviceName = "Disconnected";
        }
    }

    /**
     * Executes an Android command synchronously over WebSocket.
     *
     * @param command AndroidCommand to send
     * @return AndroidCommandResult
     */
    public AndroidCommandResult sendCommand(AndroidCommand command) {
        // Guard 1: Device Disconnection Check
        if (!isConnected()) {
            logger.warn("Command rejected: Android Companion is currently disconnected");
            return AndroidCommandResult.error(
                    command.getId(),
                    command.getTool(),
                    "NOVA Companion is currently disconnected. Please connect your Android device."
            );
        }

        // Guard 2: Command Validation Check
        CommandValidator.ValidationResult validation = commandValidator.validate(command);
        if (!validation.isValid()) {
            logger.warn("Security check failed for command '{}': {}", command.getId(), validation.getMessage());
            return AndroidCommandResult.error(command.getId(), command.getTool(), validation.getMessage());
        }

        CompletableFuture<AndroidCommandResult> future = new CompletableFuture<>();
        pendingCommands.put(command.getId(), future);

        try {
            String jsonPayload = objectMapper.writeValueAsString(command);
            logger.info("Transmitting command over WebSocket [ID={}]: {}", command.getId(), jsonPayload);
            activeSession.sendMessage(new TextMessage(jsonPayload));

            // Wait for result with 15 second timeout
            return future.get(15, TimeUnit.SECONDS);

        } catch (TimeoutException e) {
            pendingCommands.remove(command.getId());
            logger.error("Command timed out waiting for Android Companion response [ID={}]", command.getId());
            return AndroidCommandResult.error(command.getId(), command.getTool(), "Android Companion response timed out");

        } catch (Exception e) {
            pendingCommands.remove(command.getId());
            logger.error("Failed to execute command over WebSocket [ID={}]: {}", command.getId(), e.getMessage());
            return AndroidCommandResult.error(command.getId(), command.getTool(), "Command execution failed: " + e.getMessage());
        }
    }

    private void sendJson(WebSocketSession session, Object payload) throws IOException {
        if (session != null && session.isOpen()) {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
        }
    }
}
