package com.nova.backend.agent;

import com.nova.backend.dto.ChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * AgentService — Orchestrates the NOVA AI Tool-Calling Agent Loop & Multi-Step Agent Engine (Stage 3).
 */
@Service
public class AgentService {

    private static final Logger logger = LoggerFactory.getLogger(AgentService.class);

    private static final int MAX_WEB_SEARCH_CALLS = 3;
    private static final int MAX_MULTI_STEP_PLAN_LENGTH = 5;

    @Value("${ai.service.url}")
    private String aiServiceUrl;

    private final RestTemplate restTemplate;
    private final ToolExecutor toolExecutor;

    public AgentService(RestTemplate restTemplate, ToolExecutor toolExecutor) {
        this.restTemplate = restTemplate;
        this.toolExecutor = toolExecutor;
    }

    public ChatResponse processUserMessage(String userMessage, String memoryContext) {
        return processUserMessage(userMessage, memoryContext, false);
    }

    public ChatResponse processUserMessage(String userMessage, String memoryContext, boolean isConfirmed) {
        String decisionEndpoint = aiServiceUrl + "/chat";

        Map<String, Object> requestPayload = new HashMap<>();
        requestPayload.put("message", userMessage);
        if (isConfirmed) {
            requestPayload.put("confirmed", true);
        }

        if (memoryContext != null && !memoryContext.isBlank()) {
            requestPayload.put("memory_context", memoryContext);
            requestPayload.put("system_context", memoryContext);
        }

        int webSearchCallCount = 0;

        try {
            logger.info("Sending message to AI decision endpoint: {}", decisionEndpoint);
            Map<?, ?> decisionResponse = restTemplate.postForObject(decisionEndpoint, requestPayload, Map.class);

            if (decisionResponse == null || !decisionResponse.containsKey("type")) {
                throw new RuntimeException("AI service returned invalid decision payload");
            }

            String type = (String) decisionResponse.get("type");

            // Case 1: Direct text response
            if ("text_response".equals(type)) {
                String responseText = (String) decisionResponse.get("response");
                logger.info("Agent Decision: Direct text response (No tool required)");
                return new ChatResponse(responseText, null);
            }

            // Case 2: Multi-Step Tool Plan (Stage 3)
            if ("tool_plan".equals(type)) {
                List<?> stepsList = (List<?>) decisionResponse.get("steps");
                if (stepsList == null || stepsList.isEmpty()) {
                    return new ChatResponse("No valid steps in tool plan.", "multi_step");
                }

                // 1. Max Plan Length Guard (Maximum 5 steps)
                if (stepsList.size() > MAX_MULTI_STEP_PLAN_LENGTH) {
                    logger.warn("Multi-step plan length ({}) exceeds maximum allowed ({}) — rejecting plan",
                            stepsList.size(), MAX_MULTI_STEP_PLAN_LENGTH);
                    return new ChatResponse("That request contains too many actions. Please break it into smaller requests (maximum 5 actions per request).", "multi_step");
                }

                // 2. Confirmation Check Guard (e.g. lock_laptop)
                boolean requiresLockConfirmation = false;
                for (Object stepObj : stepsList) {
                    if (stepObj instanceof Map) {
                        Map<?, ?> stepMap = (Map<?, ?>) stepObj;
                        String toolName = (String) stepMap.get("tool");
                        if ("lock_laptop".equals(toolName)) {
                            requiresLockConfirmation = true;
                            break;
                        }
                    }
                }

                if (requiresLockConfirmation && !isConfirmed) {
                    logger.info("Multi-step plan contains 'lock_laptop' without user confirmation — requesting confirmation");
                    ChatResponse confirmResp = new ChatResponse(
                        "Executing your request includes locking your laptop screen. Do you want me to proceed with these actions?",
                        "multi_step"
                    );
                    confirmResp.setRequiresConfirmation(true);

                    List<Map<String, Object>> unexecutedSteps = new ArrayList<>();
                    for (Object stepObj : stepsList) {
                        if (stepObj instanceof Map) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> stepMap = (Map<String, Object>) stepObj;
                            unexecutedSteps.add(stepMap);
                        }
                    }
                    confirmResp.setSteps(unexecutedSteps);
                    return confirmResp;
                }

                // 3. Sequential Execution Loop
                List<Map<String, Object>> executedSteps = new ArrayList<>();
                boolean allSucceeded = true;

                logger.info("\n==================================================");
                logger.info("NOVA MULTI-STEP AGENT PLAN EXECUTION");
                logger.info("==================================================");
                logger.info("User message:  {}", userMessage);
                logger.info("Total steps:   {}", stepsList.size());

                for (int i = 0; i < stepsList.size(); i++) {
                    Object stepObj = stepsList.get(i);
                    if (!(stepObj instanceof Map)) continue;

                    @SuppressWarnings("unchecked")
                    Map<String, Object> stepMap = (Map<String, Object>) stepObj;
                    String toolName = (String) stepMap.get("tool");

                    @SuppressWarnings("unchecked")
                    Map<String, Object> arguments = (Map<String, Object>) stepMap.getOrDefault("arguments", new HashMap<>());

                    if ("lock_laptop".equals(toolName) && isConfirmed) {
                        arguments.put("confirmed", true);
                    }

                    logger.info("Step {}/{}: Executing tool '{}' with args {}", i + 1, stepsList.size(), toolName, arguments);

                    ToolCall toolCall = new ToolCall(toolName, arguments);
                    ToolResult toolResult = toolExecutor.execute(toolCall);

                    Map<String, Object> stepRecord = new HashMap<>();
                    stepRecord.put("tool", toolName);
                    stepRecord.put("arguments", arguments);
                    stepRecord.put("success", toolResult.isSuccess());
                    if (toolResult.getResult() != null) stepRecord.put("result", toolResult.getResult());
                    if (toolResult.getError() != null) stepRecord.put("error", toolResult.getError());

                    executedSteps.add(stepRecord);

                    if (!toolResult.isSuccess()) {
                        logger.warn("Step {}/{} ('{}') FAILED: {}. STOPPING REMAINING STEPS.",
                                i + 1, stepsList.size(), toolName, toolResult.getError());
                        allSucceeded = false;
                        break; // STOP REMAINING STEPS IMMEDIATELY!
                    } else {
                        logger.info("Step {}/{} ('{}') SUCCESS: {}", i + 1, stepsList.size(), toolName, toolResult.getResult());
                    }
                }
                logger.info("==================================================\n");

                // 4. Synthesize Natural Response
                String synthesizeEndpoint = aiServiceUrl + "/chat/synthesize";
                Map<String, Object> synthPayload = new HashMap<>();
                synthPayload.put("message", userMessage);
                synthPayload.put("tool", "multi_step");
                synthPayload.put("arguments", new HashMap<>());
                synthPayload.put("result", executedSteps);

                Map<?, ?> synthResponse = restTemplate.postForObject(synthesizeEndpoint, synthPayload, Map.class);
                String finalResponseText;
                if (synthResponse != null && synthResponse.containsKey("response")) {
                    finalResponseText = (String) synthResponse.get("response");
                } else {
                    finalResponseText = allSucceeded
                        ? "Done. Executed all actions successfully."
                        : "Partially completed actions. Stopped due to step failure.";
                }

                ChatResponse response = new ChatResponse(finalResponseText, "multi_step");
                response.setSteps(executedSteps);
                return response;
            }

            // Case 3: Single Tool Call
            if ("tool_call".equals(type)) {
                Map<?, ?> toolCallMap = (Map<?, ?>) decisionResponse.get("tool_call");
                if (toolCallMap == null || !toolCallMap.containsKey("tool")) {
                    throw new RuntimeException("AI service requested tool call but provided no tool payload");
                }

                String toolName = (String) toolCallMap.get("tool");

                if ("web_search".equals(toolName)) {
                    webSearchCallCount++;
                    if (webSearchCallCount > MAX_WEB_SEARCH_CALLS) {
                        logger.warn("web_search call limit ({}) reached — stopping search loop", MAX_WEB_SEARCH_CALLS);
                        return new ChatResponse("I've reached the search limit for this request. Please refine your query and try again.", toolName);
                    }
                }

                @SuppressWarnings("unchecked")
                Map<String, Object> arguments = (Map<String, Object>) toolCallMap.get("arguments");
                if (arguments == null) {
                    arguments = new HashMap<>();
                }

                if ("lock_laptop".equals(toolName) && isConfirmed) {
                    arguments.put("confirmed", true);
                }

                ToolCall toolCall = new ToolCall(toolName, arguments);

                logger.info("\n==================================================");
                logger.info("NOVA AGENT DEBUG INFO");
                logger.info("==================================================");
                logger.info("User message:   {}", userMessage);
                logger.info("Selected tool:  {}", toolName);
                logger.info("Arguments:      {}", arguments);

                ToolResult toolResult = toolExecutor.execute(toolCall);

                logger.info("Tool result:    success={}, error={}", toolResult.isSuccess(), toolResult.getError());
                logger.info("==================================================\n");

                if (!toolResult.isSuccess()) {
                    if ("web_search".equals(toolName)) {
                        String errorMsg = toolResult.getError() != null ? toolResult.getError() : "Web search is currently unavailable.";
                        return new ChatResponse(errorMsg, toolName);
                    }
                    if (toolResult.getError() != null && toolResult.getError().contains("CONFIRMATION_REQUIRED")) {
                        ChatResponse confirmResp = new ChatResponse(
                            "Locking your laptop screen requires confirmation. Do you want me to proceed?",
                            toolName
                        );
                        confirmResp.setRequiresConfirmation(true);
                        return confirmResp;
                    }
                    String safeErrorMessage = "Tool '" + toolName + "' execution message: " + toolResult.getError();
                    return new ChatResponse(safeErrorMessage, toolName);
                }

                List<Map<String, String>> sources = extractSources(toolName, toolResult.getResult());

                String synthesizeEndpoint = aiServiceUrl + "/chat/synthesize";
                Map<String, Object> synthPayload = new HashMap<>();
                synthPayload.put("message", userMessage);
                synthPayload.put("tool", toolName);
                synthPayload.put("arguments", arguments);
                synthPayload.put("result", toolResult.getResult());
                if (!sources.isEmpty()) {
                    synthPayload.put("sources", sources);
                }

                Map<?, ?> synthResponse = restTemplate.postForObject(synthesizeEndpoint, synthPayload, Map.class);
                String finalResponseText = (synthResponse != null && synthResponse.containsKey("response"))
                    ? (String) synthResponse.get("response")
                    : "Tool " + toolName + " result: " + toolResult.getResult();

                ChatResponse chatResponse = new ChatResponse(finalResponseText, toolName);
                if (!sources.isEmpty()) {
                    chatResponse.setSources(sources);
                }
                return chatResponse;
            }

            throw new RuntimeException("Unknown agent response type: " + type);

        } catch (ResourceAccessException e) {
            logger.error("AI service unreachable: {}", e.getMessage());
            throw new RuntimeException("AI service is currently unavailable. Please ensure it is running.");

        } catch (Exception e) {
            logger.error("Error in AgentService execution: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process request: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, String>> extractSources(String toolName, Object result) {
        if (!"web_search".equals(toolName) || result == null) {
            return Collections.emptyList();
        }
        try {
            Map<?, ?> resultMap = (Map<?, ?>) result;
            List<?> rawList = (List<?>) resultMap.get("results");
            if (rawList == null || rawList.isEmpty()) {
                return Collections.emptyList();
            }
            List<Map<String, String>> sources = new ArrayList<>();
            for (Object item : rawList) {
                if (item instanceof Map) {
                    sources.add((Map<String, String>) item);
                }
            }
            return sources;
        } catch (Exception e) {
            logger.warn("Could not extract sources from web_search result: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
