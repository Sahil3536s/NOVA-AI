package com.nova.backend;

import com.nova.backend.agent.ToolCall;
import com.nova.backend.agent.ToolExecutor;
import com.nova.backend.agent.ToolResult;
import com.nova.backend.tools.CalculatorTool;
import com.nova.backend.tools.DateTimeTool;
import com.nova.backend.tools.SummarizerTool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Automated tests for Stage 2 tools, security checks, and tool executor.
 */
public class Stage2ToolsTest {

    private CalculatorTool calculatorTool;
    private DateTimeTool dateTimeTool;
    private SummarizerTool summarizerTool;
    private ToolExecutor toolExecutor;

    @BeforeEach
    void setUp() {
        calculatorTool = new CalculatorTool();
        dateTimeTool = new DateTimeTool();
        summarizerTool = new SummarizerTool();
        toolExecutor = new ToolExecutor(Arrays.asList(calculatorTool, dateTimeTool, summarizerTool));
    }

    @Test
    void testCalculatorValidExpressions() {
        assertEquals(425.0, CalculatorTool.evaluate("25 * 17"));
        assertEquals(25.0, CalculatorTool.evaluate("100 / 4"));
        assertEquals(150.0, CalculatorTool.evaluate("(100 + 50)"));
        assertEquals(300.0, CalculatorTool.evaluate("(100 + 50) * 2"));
        assertEquals(0.15, CalculatorTool.evaluate("15%"));
    }

    @Test
    void testCalculatorDivisionByZero() {
        Map<String, Object> args = new HashMap<>();
        args.put("expression", "10 / 0");

        ToolResult result = calculatorTool.execute(args);
        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("Division by zero"));
    }

    @Test
    void testCalculatorUnsafeInputRejection() {
        Map<String, Object> args = new HashMap<>();
        args.put("expression", "System.exit(0)");

        ToolResult result = calculatorTool.execute(args);
        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("Unsupported character"));
    }

    @Test
    void testDateTimeToolExecution() {
        ToolResult result = dateTimeTool.execute(new HashMap<>());
        assertTrue(result.isSuccess());
        assertNotNull(result.getResult());

        @SuppressWarnings("unchecked")
        Map<String, String> data = (Map<String, String>) result.getResult();
        assertNotNull(data.get("date"));
        assertNotNull(data.get("time"));
        assertNotNull(data.get("timezone"));
    }

    @Test
    void testSummarizerToolExecution() {
        Map<String, Object> args = new HashMap<>();
        args.put("text", "NOVA is an AI Personal Operating System. It is built using React, Spring Boot, and FastAPI.");

        ToolResult result = summarizerTool.execute(args);
        assertTrue(result.isSuccess());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) result.getResult();
        assertTrue((int) data.get("word_count") > 0);
        assertEquals(2, data.get("sentence_count"));
    }

    @Test
    void testUnknownToolRejection() {
        ToolCall unknownCall = new ToolCall("exec_shell", new HashMap<>());
        ToolResult result = toolExecutor.execute(unknownCall);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("is not available or registered"));
    }
}
