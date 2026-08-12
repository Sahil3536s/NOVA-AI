package com.nova.backend.tools;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Current date/time tool for NOVA AI Agent.
 *
 * Returns structured current date, time, and timezone from system clock.
 * Ensures LLM never guesses the current time.
 */
@Component
public class DateTimeTool implements Tool {

    @Override
    public String getName() {
        return "get_current_datetime";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", new HashMap<>());

        return new ToolDefinition(
                getName(),
                "Returns the accurate current date, time, and timezone from the server clock.",
                parameters
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        try {
            ZonedDateTime now = ZonedDateTime.now();

            Map<String, String> data = new HashMap<>();
            data.put("date", now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            data.put("time", now.format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            data.put("day_of_week", now.getDayOfWeek().name());
            data.put("timezone", now.getZone().getId());

            return ToolResult.ok(getName(), data);

        } catch (Exception e) {
            return ToolResult.error(getName(), "Failed to retrieve current date/time: " + e.getMessage());
        }
    }
}
