package com.nova.backend.service;

import com.nova.backend.agent.AgentService;
import com.nova.backend.context.ContextService;
import com.nova.backend.dto.ChatResponse;
import com.nova.backend.memory.service.MemoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Service facade delegating chat processing to AgentService.
 */
@Service
public class ChatService {

    private static final Logger logger = LoggerFactory.getLogger(ChatService.class);

    private final AgentService agentService;
    private final MemoryService memoryService;
    private final ContextService contextService;

    public ChatService(AgentService agentService, MemoryService memoryService, ContextService contextService) {
        this.agentService = agentService;
        this.memoryService = memoryService;
        this.contextService = contextService;
    }

    public ChatResponse getAIResponse(String message) {
        return getAIResponse(message, false);
    }

    public ChatResponse getAIResponse(String message, boolean isConfirmed) {

        // ── Stage 5: Intercept explicit memory commands ────────────────
        try {
            Optional<String> memoryCommandResult = memoryService.detectAndHandleMemoryCommand(message);
            if (memoryCommandResult.isPresent()) {
                logger.info("Memory command detected and handled");
                return new ChatResponse(memoryCommandResult.get(), null, false);
            }
        } catch (Exception e) {
            logger.warn("Memory command detection failed: {}. Continuing without memory.", e.getMessage());
        }

        // ── Stage 8: Build rich system context ──
        String systemContext = "";
        boolean memoryUsed = false;
        try {
            systemContext = contextService.buildSystemContext(message);
            memoryUsed = systemContext.contains("Stored Memories:");
            logger.info("System context compiled for AI request");
        } catch (Exception e) {
            logger.warn("Context compilation failed: {}. Continuing without extra context.", e.getMessage());
        }

        // ── Delegate to AI Agent ──────────────────────────────────────
        ChatResponse response = agentService.processUserMessage(message, systemContext, isConfirmed);
        response.setMemoryUsed(memoryUsed);
        return response;
    }
}
