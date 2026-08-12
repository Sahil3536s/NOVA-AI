package com.nova.backend.tools;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;

import java.util.Map;

/**
 * Interface that all NOVA agent tools must implement.
 */
public interface Tool {

    /**
     * @return The unique name of the tool (e.g. "calculator")
     */
    String getName();

    /**
     * @return Structured ToolDefinition schema for LLM function calling
     */
    ToolDefinition getDefinition();

    /**
     * Executes the tool with validated arguments and returns a ToolResult.
     *
     * @param arguments Parameters extracted from LLM tool call
     * @return ToolResult containing output or error message
     */
    ToolResult execute(Map<String, Object> arguments);
}
