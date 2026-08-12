package com.nova.backend.memory.controller;

import com.nova.backend.memory.dto.MemoryRequest;
import com.nova.backend.memory.dto.MemoryResponse;
import com.nova.backend.memory.service.MemoryService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for NOVA's persistent memory system (Stage 5).
 *
 * Endpoints:
 *   GET    /api/memory           — Get all memories
 *   GET    /api/memory/search    — Search memories by keyword
 *   POST   /api/memory           — Create a memory
 *   PUT    /api/memory/{id}      — Update a memory
 *   DELETE /api/memory/{id}      — Delete a single memory
 *   DELETE /api/memory           — Clear all memories (requires ?confirm=true)
 */
@RestController
@RequestMapping("/api/memory")
public class MemoryController {

    private static final Logger logger = LoggerFactory.getLogger(MemoryController.class);

    private final MemoryService memoryService;

    public MemoryController(MemoryService memoryService) {
        this.memoryService = memoryService;
    }

    /** Get all stored memories (sorted by importance, then recency) */
    @GetMapping
    public ResponseEntity<List<MemoryResponse>> getAllMemories() {
        try {
            List<MemoryResponse> memories = memoryService.getAllMemories();
            return ResponseEntity.ok(memories);
        } catch (Exception e) {
            logger.error("Failed to retrieve memories: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }

    /** Search memories by keyword in key or value */
    @GetMapping("/search")
    public ResponseEntity<List<MemoryResponse>> searchMemories(@RequestParam(defaultValue = "") String q) {
        try {
            return ResponseEntity.ok(memoryService.searchMemories(q));
        } catch (Exception e) {
            logger.error("Memory search failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }

    /** Create a new memory (or update if same key exists) */
    @PostMapping
    public ResponseEntity<MemoryResponse> createMemory(@RequestBody @Valid MemoryRequest request) {
        try {
            MemoryResponse response = memoryService.createOrUpdateMemory(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            logger.error("Failed to create memory: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /** Update an existing memory by ID */
    @PutMapping("/{id}")
    public ResponseEntity<MemoryResponse> updateMemory(@PathVariable Long id,
                                                        @RequestBody @Valid MemoryRequest request) {
        try {
            return memoryService.updateMemory(id, request)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            logger.error("Failed to update memory {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /** Delete a single memory by ID */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteMemory(@PathVariable Long id) {
        try {
            boolean deleted = memoryService.deleteMemory(id);
            if (deleted) {
                return ResponseEntity.ok(Map.of("success", true, "message", "Memory deleted"));
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "message", "Memory not found"));
        } catch (Exception e) {
            logger.error("Failed to delete memory {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to delete memory"));
        }
    }

    /**
     * Clear ALL memories. Requires ?confirm=true to prevent accidental deletion.
     * Example: DELETE /api/memory?confirm=true
     */
    @DeleteMapping
    public ResponseEntity<Map<String, Object>> clearAllMemories(
            @RequestParam(defaultValue = "false") boolean confirm) {
        if (!confirm) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false,
                                 "message", "Add ?confirm=true to clear all memories"));
        }
        try {
            int count = memoryService.clearAllMemories();
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Cleared " + count + " " + (count == 1 ? "memory" : "memories")
            ));
        } catch (Exception e) {
            logger.error("Failed to clear all memories: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to clear memories"));
        }
    }
}
