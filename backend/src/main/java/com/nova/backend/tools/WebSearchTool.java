package com.nova.backend.tools;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;
import com.nova.backend.search.exception.SearchException;
import com.nova.backend.search.model.SearchResult;
import com.nova.backend.search.service.WebSearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Web Search Tool for NOVA AI Agent — Stage 6.
 *
 * Registered as a safe tool in ToolExecutor at startup.
 * Only executed when the AI explicitly requests it via tool calling.
 *
 * Security:
 * - Goes through the same ToolExecutor validation as all other tools.
 * - Delegates to WebSearchService for query validation and result limiting.
 * - Never executes arbitrary code or accesses local files.
 * - Provider API key is never included in tool arguments or results.
 */
@Component
public class WebSearchTool implements Tool {

    private static final Logger logger = LoggerFactory.getLogger(WebSearchTool.class);

    /** Absolute maximum results this tool will ever return */
    private static final int HARD_MAX_RESULTS = 10;

    /** Default max results when the AI does not specify */
    private static final int DEFAULT_MAX_RESULTS = 5;

    private final WebSearchService webSearchService;

    public WebSearchTool(WebSearchService webSearchService) {
        this.webSearchService = webSearchService;
    }

    @Override
    public String getName() {
        return "web_search";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> queryProp = new HashMap<>();
        queryProp.put("type", "string");
        queryProp.put("description", "The search query to look up on the internet. Be specific and concise.");

        Map<String, Object> maxResultsProp = new HashMap<>();
        maxResultsProp.put("type", "integer");
        maxResultsProp.put("description", "Maximum number of results to return (1–10). Default is 5.");

        Map<String, Object> props = new HashMap<>();
        props.put("query", queryProp);
        props.put("max_results", maxResultsProp);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", props);
        parameters.put("required", new String[]{"query"});

        return new ToolDefinition(
                getName(),
                "Search the internet for current, real-time, or factual information. " +
                "Use for: latest news, current prices, recent events, software versions, " +
                "current company information, sports results, or any information that may " +
                "have changed since the AI model was trained.",
                parameters
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        // ── Validate arguments ─────────────────────────────────────────────
        if (arguments == null || !arguments.containsKey("query")) {
            return ToolResult.error(getName(), "Missing required parameter 'query'");
        }

        Object queryObj = arguments.get("query");
        if (queryObj == null || queryObj.toString().isBlank()) {
            return ToolResult.error(getName(), "Search query cannot be empty");
        }

        String query = queryObj.toString().trim();

        // Parse max_results (default to 5 if missing or invalid)
        int maxResults = DEFAULT_MAX_RESULTS;
        if (arguments.containsKey("max_results")) {
            try {
                maxResults = Integer.parseInt(arguments.get("max_results").toString());
                maxResults = Math.max(1, Math.min(maxResults, HARD_MAX_RESULTS));
            } catch (NumberFormatException e) {
                logger.warn("Invalid max_results value '{}', using default {}", 
                            arguments.get("max_results"), DEFAULT_MAX_RESULTS);
                maxResults = DEFAULT_MAX_RESULTS;
            }
        }

        logger.info("WebSearchTool executing: query='{}', max_results={}", query, maxResults);

        // ── Execute search ────────────────────────────────────────────────
        try {
            List<SearchResult> results = webSearchService.search(query, maxResults);

            if (results.isEmpty()) {
                // Return a structured result so the AI can synthesize a "no results" response
                Map<String, Object> emptyResult = new HashMap<>();
                emptyResult.put("query", query);
                emptyResult.put("results", new ArrayList<>());
                emptyResult.put("result_count", 0);
                emptyResult.put("message", "No results found for: " + query);
                return ToolResult.ok(getName(), emptyResult);
            }

            // Serialize results into a structured format for AI synthesis
            List<Map<String, String>> serialized = new ArrayList<>();
            for (SearchResult r : results) {
                Map<String, String> entry = new HashMap<>();
                entry.put("title",   r.getTitle());
                entry.put("url",     r.getUrl());
                entry.put("snippet", r.getSnippet());
                entry.put("source",  r.getSource());
                serialized.add(entry);
            }

            Map<String, Object> toolResult = new HashMap<>();
            toolResult.put("query",        query);
            toolResult.put("results",      serialized);
            toolResult.put("result_count", results.size());

            return ToolResult.ok(getName(), toolResult);

        } catch (SearchException e) {
            logger.warn("WebSearchTool: search failed — {}", e.getMessage());
            return ToolResult.error(getName(), e.getMessage());
        }
    }
}
