package com.nova.backend.desktop;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

/**
 * DesktopConnectionManager — Manages persistent WebSocket connection with NOVA Windows Desktop Agent (Stage 1).
 *
 * Responsibilities:
 * 1. Handles registration handshake (/ws/desktop).
 * 2. Tracks desktop connection status (isConnected, deviceName, operatingSystem, agentVersion).
 * 3. Delivers commands (ping, get_device_info) with 10-second timeout.
 * 4. Receives COMMAND_RESULT responses.
 * 5. Cleanly handles disconnected sessions and rejects malformed messages.
 */
@Component
public class DesktopConnectionManager extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(DesktopConnectionManager.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    private WebSocketSession activeSession;
    private boolean isRegistered = false;
    private String deviceName = "Disconnected";
    private String operatingSystem = "Unknown";
    private String agentVersion = "N/A";

    // Track pending async response futures keyed by command ID
    private final Map<String, CompletableFuture<Map<String, Object>>> pendingCommands = new ConcurrentHashMap<>();

    public synchronized boolean isConnected() {
        return activeSession != null && activeSession.isOpen() && isRegistered;
    }

    public String getConnectedDeviceName() {
        return isConnected() ? deviceName : "Disconnected";
    }

    public String getOperatingSystem() {
        return isConnected() ? operatingSystem : "N/A";
    }

    public String getAgentVersion() {
        return isConnected() ? agentVersion : "N/A";
    }

    @Override
    public synchronized void afterConnectionEstablished(WebSocketSession session) throws Exception {
        logger.info("Desktop Agent WebSocket connection established from: {}", session.getRemoteAddress());
        this.activeSession = session;
        this.isRegistered = false;
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        logger.debug("Received desktop WebSocket message: {}", payload);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> msgMap = objectMapper.readValue(payload, Map.class);
            String type = (String) msgMap.get("type");

            if ("DESKTOP_REGISTER".equalsIgnoreCase(type)) {
                handleRegistration(session, msgMap);
            } else if ("COMMAND_RESULT".equalsIgnoreCase(type)) {
                handleCommandResult(msgMap);
            } else {
                logger.warn("Received unrecognized desktop message type: '{}'", type);
            }
        } catch (Exception e) {
            logger.error("Error processing desktop WebSocket message: {}", e.getMessage());
        }
    }

    private synchronized void handleRegistration(WebSocketSession session, Map<String, Object> msgMap) throws IOException {
        String devName = (String) msgMap.getOrDefault("deviceName", "Windows Laptop");
        String osInfo = (String) msgMap.getOrDefault("operatingSystem", "Windows");
        String ver = (String) msgMap.getOrDefault("agentVersion", "1.0.0");

        this.deviceName = devName;
        this.operatingSystem = osInfo;
        this.agentVersion = ver;
        this.isRegistered = true;

        logger.info("==================================================");
        logger.info("NOVA DESKTOP AGENT CONNECTED & REGISTERED");
        logger.info("Device Name:  {}", this.deviceName);
        logger.info("OS Info:      {}", this.operatingSystem);
        logger.info("Agent Ver:    {}", this.agentVersion);
        logger.info("==================================================");

        Map<String, Object> ack = new HashMap<>();
        ack.put("type", "DESKTOP_REGISTER_RESULT");
        ack.put("success", true);
        ack.put("message", "Desktop registered successfully");

        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(ack)));
    }

    private void handleCommandResult(Map<String, Object> msgMap) {
        String cmdId = (String) msgMap.get("id");
        if (cmdId != null && pendingCommands.containsKey(cmdId)) {
            CompletableFuture<Map<String, Object>> future = pendingCommands.remove(cmdId);
            if (future != null) {
                future.complete(msgMap);
            }
        }
    }

    /**
     * Sends a ping command to the Desktop Agent and waits for a pong response (10s timeout).
     *
     * @return Map containing success status and message/result
     */
    public Map<String, Object> sendPing() {
        if (!isConnected()) {
          return Map.of("success", false, "message", "Desktop agent is disconnected");
        }

        String commandId = "cmd-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> commandPayload = new HashMap<>();
        commandPayload.put("id", commandId);
        commandPayload.put("type", "COMMAND");
        commandPayload.put("command", "ping");

        CompletableFuture<Map<String, Object>> future = new CompletableFuture<>();
        pendingCommands.put(commandId, future);

        try {
            synchronized (this) {
                if (activeSession == null || !activeSession.isOpen()) {
                    pendingCommands.remove(commandId);
                    return Map.of("success", false, "message", "Desktop session closed");
                }
                activeSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(commandPayload)));
            }

            logger.info("Sent ping command to Desktop Agent [id={}]", commandId);
            Map<String, Object> response = future.get(10, TimeUnit.SECONDS);

            boolean success = Boolean.TRUE.equals(response.get("success"));
            Object result = response.get("result");

            if (success && "pong".equals(result)) {
                return Map.of("success", true, "message", "Connection successful", "result", "pong");
            } else {
                return Map.of("success", false, "message", "Ping failed: " + response.get("error"));
            }

        } catch (TimeoutException e) {
            pendingCommands.remove(commandId);
            logger.warn("Ping command to Desktop Agent timed out [id={}]", commandId);
            return Map.of("success", false, "message", "Desktop ping timed out");
        } catch (Exception e) {
            pendingCommands.remove(commandId);
            logger.error("Failed to send ping command to Desktop Agent: {}", e.getMessage());
            return Map.of("success", false, "message", "Ping failed: " + e.getMessage());
        }
    }

    /**
     * Dispatches a structured desktop command to the connected Python Desktop Agent.
     *
     * @param commandName Approved tool command name (e.g. 'open_application', 'get_system_stats')
     * @param arguments   Command arguments map
     * @return Result map containing success status and result/error
     */
    public Map<String, Object> sendCommand(String commandName, Map<String, Object> arguments) {
        if (!isConnected()) {
            return Map.of("success", false, "error", "Laptop is disconnected. Please connect the Desktop Agent.");
        }

        String commandId = "cmd-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> commandPayload = new HashMap<>();
        commandPayload.put("id", commandId);
        commandPayload.put("type", "COMMAND");
        commandPayload.put("command", commandName);
        if (arguments != null) {
            commandPayload.put("arguments", arguments);
        }

        CompletableFuture<Map<String, Object>> future = new CompletableFuture<>();
        pendingCommands.put(commandId, future);

        try {
            synchronized (this) {
                if (activeSession == null || !activeSession.isOpen()) {
                    pendingCommands.remove(commandId);
                    return Map.of("success", false, "error", "Desktop session closed");
                }
                activeSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(commandPayload)));
            }

            logger.info("Sent desktop command '{}' [id={}] with args: {}", commandName, commandId, arguments);
            Map<String, Object> response = future.get(10, TimeUnit.SECONDS);

            boolean success = Boolean.TRUE.equals(response.get("success"));
            Map<String, Object> resMap = new HashMap<>();
            resMap.put("success", success);
            if (response.containsKey("result")) resMap.put("result", response.get("result"));
            if (response.containsKey("error")) resMap.put("error", response.get("error"));
            if (response.containsKey("volume")) resMap.put("volume", response.get("volume"));
            return resMap;

        } catch (TimeoutException e) {
            pendingCommands.remove(commandId);
            logger.warn("Desktop command '{}' timed out [id={}]", commandName, commandId);
            return Map.of("success", false, "error", "Desktop command timed out");
        } catch (Exception e) {
            pendingCommands.remove(commandId);
            logger.error("Error executing desktop command '{}': {}", commandName, e.getMessage());
            return Map.of("success", false, "error", "Command failed: " + e.getMessage());
        }
    }


    @Override
    public synchronized void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        logger.info("Desktop Agent WebSocket connection closed: {}", status.getReason());
        this.activeSession = null;
        this.isRegistered = false;
        this.deviceName = "Disconnected";
        this.operatingSystem = "N/A";
        this.agentVersion = "N/A";
        this.pendingCommands.clear();
    }

    public synchronized void disconnectDesktop() {
        if (activeSession != null && activeSession.isOpen()) {
            try {
                activeSession.close(CloseStatus.NORMAL);
            } catch (IOException ignored) {}
        }
        this.activeSession = null;
        this.isRegistered = false;
        this.deviceName = "Disconnected";
        this.operatingSystem = "N/A";
        this.agentVersion = "N/A";
        logger.info("Desktop Agent manually disconnected");
    }
}
