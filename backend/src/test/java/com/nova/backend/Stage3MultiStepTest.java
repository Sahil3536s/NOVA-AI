package com.nova.backend;

import com.nova.backend.agent.AgentService;
import com.nova.backend.dto.ChatResponse;
import com.nova.backend.desktop.DesktopConnectionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage 3 — Multi-Step AI Agent Integration Tests
 */
@SpringBootTest
public class Stage3MultiStepTest {

    @Autowired
    private AgentService agentService;

    @Autowired
    private DesktopConnectionManager desktopConnectionManager;

    @AfterEach
    void tearDown() {
        desktopConnectionManager.disconnectDesktop();
    }

    // ── Test 1: lock_laptop requires confirmation when unconfirmed ─────────────
    @Test
    void testLockLaptopRequiresConfirmationInPlan() {
        ChatResponse response = agentService.processUserMessage("Open Chrome and lock my laptop", "", false);
        assertNotNull(response);
        assertTrue(response.isRequiresConfirmation());
        assertTrue(response.getResponse().toLowerCase().contains("locking your laptop"));
    }

    // ── Test 2: Single tool call works seamlessly ──────────────────────────────
    @Test
    void testSingleToolCallFlow() {
        ChatResponse response = agentService.processUserMessage("What time is it?", "", false);
        assertNotNull(response);
        assertNotNull(response.getResponse());
        assertFalse(response.getResponse().isBlank());
    }
}
