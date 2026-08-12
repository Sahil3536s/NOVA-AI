package com.nova.backend.controller;

import com.nova.backend.dto.ChatRequest;
import com.nova.backend.dto.ChatResponse;
import com.nova.backend.service.ChatService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the NOVA chat API.
 * Accepts POST /api/chat requests from the React frontend.
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    private static final Logger logger = LoggerFactory.getLogger(ChatController.class);

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * Receives a user message, forwards it to the AI service, and returns the response.
     *
     * @param request ChatRequest containing the user's message and optional confirmation flag
     * @return ChatResponse containing NOVA's reply
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody @Valid ChatRequest request) {
        logger.info("Received chat request (length={}, confirmed={})", request.getMessage().length(), request.isConfirmed());

        ChatResponse response = chatService.getAIResponse(request.getMessage(), request.isConfirmed());

        logger.info("Returning AI response to frontend");
        return ResponseEntity.ok(response);
    }
}
