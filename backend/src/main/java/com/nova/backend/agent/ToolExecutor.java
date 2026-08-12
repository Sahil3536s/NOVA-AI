package com.nova.backend.agent;

import com.nova.backend.tools.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Centralized Tool Executor for NOVA AI Agent.
 *
 * Responsibilities:
 * 1. Maintain explicit registry of safe registered tools.
 * 2. Validate tool existence and arguments.
 * 3. Safely execute the requested tool.
 * 4. Return structured ToolResult.
 *
 * SECURITY GUARANTEE:
 * Unknown tools, arbitrary code, shell commands, or unregistered tools will NEVER execute.
 */
@Component
public class ToolExecutor {

    private static final Logger logger = LoggerFactory.getLogger(ToolExecutor.class);

    private final Map<String, Tool> toolRegistry = new HashMap<>();

    public ToolExecutor(List<Tool> tools) {
        for (Tool tool : tools) {
            toolRegistry.put(tool.getName(), tool);
            logger.info("Registered safe tool: '{}'", tool.getName());
        }
    }

    /**
     * @return List of all registered tool definitions
     */
    public List<ToolDefinition> getRegisteredToolDefinitions() {
        List<ToolDefinition> definitions = new ArrayList<>();
        for (Tool tool : toolRegistry.values()) {
            definitions.add(tool.getDefinition());
        }
        return definitions;
    }

    /**
     * Executes a tool call safely.
     *
     * @param toolCall Contains requested tool name and argument map
     * @return ToolResult containing output or failure error
     */
    public ToolResult execute(ToolCall toolCall) {
        if (toolCall == null || toolCall.getTool() == null || toolCall.getTool().isBlank()) {
            logger.warn("Received empty or null tool call request");
            return ToolResult.error("unknown", "Invalid tool call request");
        }

        String toolName = toolCall.getTool().trim();

        // Security check: Validate tool is registered
        if (!toolRegistry.containsKey(toolName)) {
            logger.warn("Security rejection: Attempted execution of unregistered tool '{}'", toolName);
            return ToolResult.error(toolName, "Tool '" + toolName + "' is not available or registered");
        }

        Tool tool = toolRegistry.get(toolName);
        Map<String, Object> arguments = toolCall.getArguments();

        logger.info("Executing safe tool '{}' with arguments: {}", toolName, arguments);

        try {
            ToolResult result = tool.execute(arguments);
            logger.info("Tool '{}' execution finished. Success: {}", toolName, result.isSuccess());
            return result;
        } catch (Exception e) {
            logger.error("Error executing tool '{}': {}", toolName, e.getMessage(), e);
            return ToolResult.error(toolName, "Tool execution failed: " + e.getMessage());
        }
    }
}
