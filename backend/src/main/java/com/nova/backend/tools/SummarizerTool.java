package com.nova.backend.tools;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Text Summarizer tool for NOVA AI Agent.
 *
 * Validates, structures, and prepares text for summarization.
 */
@Component
public class SummarizerTool implements Tool {

    @Override
    public String getName() {
        return "summarize_text";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> textProp = new HashMap<>();
        textProp.put("type", "string");
        textProp.put("description", "The long text content or article that needs to be summarized.");

        Map<String, Object> props = new HashMap<>();
        props.put("text", textProp);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", props);
        parameters.put("required", new String[]{"text"});

        return new ToolDefinition(
                getName(),
                "Summarizes long text or articles provided by the user into key points.",
                parameters
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        if (arguments == null || !arguments.containsKey("text")) {
            return ToolResult.error(getName(), "Missing required parameter 'text'");
        }

        Object textObj = arguments.get("text");
        if (textObj == null || textObj.toString().trim().isEmpty()) {
            return ToolResult.error(getName(), "Text to summarize cannot be empty");
        }

        String rawText = textObj.toString().trim();
        int characterCount = rawText.length();
        String[] words = rawText.split("\\s+");
        int wordCount = words.length;

        // Structured extraction of sentences for processing
        String[] sentences = rawText.split("(?<=[.!?])\\s+");

        Map<String, Object> structuredResult = new HashMap<>();
        structuredResult.put("original_length", characterCount);
        structuredResult.put("word_count", wordCount);
        structuredResult.put("sentence_count", sentences.length);
        structuredResult.put("text_to_summarize", rawText);

        return ToolResult.ok(getName(), structuredResult);
    }
}
