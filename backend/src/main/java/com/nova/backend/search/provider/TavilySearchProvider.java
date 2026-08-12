package com.nova.backend.search.provider;

import com.nova.backend.search.exception.SearchException;
import com.nova.backend.search.model.SearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Tavily AI search provider implementation.
 *
 * Tavily is purpose-built for AI agents — it returns pre-cleaned JSON snippets,
 * not raw HTML pages, making it ideal for NOVA's tool-calling pipeline.
 *
 * API docs: https://docs.tavily.com/docs/rest-api/api-reference
 * Free tier: 1,000 searches/month
 *
 * Security:
 * - API key read from env var TAVILY_API_KEY, NEVER logged or returned to frontend.
 * - Snippets are HTML-stripped before returning.
 * - Provider name logged at startup for traceability.
 */
@Component
public class TavilySearchProvider implements SearchProvider {

    private static final Logger logger = LoggerFactory.getLogger(TavilySearchProvider.class);

    private static final String TAVILY_API_URL = "https://api.tavily.com/search";

    /** Strip any residual HTML tags from snippets */
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");

    @Value("${search.tavily.api-key:}")
    private String apiKey;

    private final RestTemplate restTemplate;

    public TavilySearchProvider(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        logger.info("TavilySearchProvider initialized");
    }

    @Override
    public String getProviderName() {
        return "Tavily";
    }

    @Override
    public List<SearchResult> search(String query, int maxResults) throws SearchException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new SearchException(
                "Web search is not configured. Please set the TAVILY_API_KEY environment variable.");
        }

        try {
            // Build request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("api_key", apiKey);
            requestBody.put("query", query);
            requestBody.put("max_results", maxResults);
            requestBody.put("search_depth", "basic");
            requestBody.put("include_answer", false);
            requestBody.put("include_raw_content", false);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

            logger.info("Calling Tavily search for query (length={})", query.length());

            ResponseEntity<Map> response = restTemplate.postForEntity(
                URI.create(TAVILY_API_URL), request, Map.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new SearchException("Search provider returned an unsuccessful response");
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> rawResults =
                (List<Map<String, Object>>) response.getBody().get("results");

            if (rawResults == null || rawResults.isEmpty()) {
                logger.info("Tavily returned 0 results for query");
                return Collections.emptyList();
            }

            List<SearchResult> results = new ArrayList<>();
            for (Map<String, Object> raw : rawResults) {
                String title   = sanitize(getString(raw, "title"));
                String url     = sanitize(getString(raw, "url"));
                String snippet = sanitize(getString(raw, "content"));
                String source  = extractDomain(url);

                // Skip results with empty URL or title
                if (url.isBlank() || title.isBlank()) continue;

                results.add(new SearchResult(title, url, snippet, source));
            }

            logger.info("Tavily returned {} results", results.size());
            return results;

        } catch (SearchException e) {
            throw e;
        } catch (Exception e) {
            // Never expose raw exception message to caller (may contain URL/API details)
            logger.error("Tavily search failed: {} — {}", e.getClass().getSimpleName(), e.getMessage());
            throw new SearchException("Web search is currently unavailable. Please try again shortly.");
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private String getString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : "";
    }

    /**
     * Strips HTML tags and trims whitespace from a snippet.
     * Web content is untrusted — this prevents HTML injection into the AI prompt.
     */
    private String sanitize(String text) {
        if (text == null) return "";
        String stripped = HTML_TAG_PATTERN.matcher(text).replaceAll(" ");
        // Collapse multiple spaces
        return stripped.replaceAll("\\s+", " ").trim();
    }

    /**
     * Extracts the human-readable domain from a URL.
     * e.g. "https://react.dev/blog/..." → "react.dev"
     */
    private String extractDomain(String url) {
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            if (host == null) return url;
            // Remove www. prefix
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return url;
        }
    }
}
