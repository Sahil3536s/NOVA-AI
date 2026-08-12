package com.nova.backend.search.service;

import com.nova.backend.search.cache.SearchCache;
import com.nova.backend.search.exception.SearchException;
import com.nova.backend.search.model.SearchResult;
import com.nova.backend.search.provider.SearchProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * WebSearchService — Orchestrates the complete web search flow.
 *
 * Responsibilities:
 * 1. Validate query and enforce limits.
 * 2. Check cache — return cached results if fresh.
 * 3. Delegate to the configured SearchProvider.
 * 4. Store results in cache.
 * 5. Never expose provider secrets or raw HTTP details to callers.
 *
 * Configuration (application.properties):
 *   search.max-results-cap=10     — hard cap on max_results
 *   search.query.max-length=500   — max allowed query length
 */
@Service
public class WebSearchService {

    private static final Logger logger = LoggerFactory.getLogger(WebSearchService.class);

    private static final int DEFAULT_MAX_RESULTS = 5;

    @Value("${search.max-results-cap:10}")
    private int maxResultsCap;

    @Value("${search.query.max-length:500}")
    private int maxQueryLength;

    private final SearchProvider searchProvider;
    private final SearchCache searchCache;

    public WebSearchService(SearchProvider searchProvider, SearchCache searchCache) {
        this.searchProvider = searchProvider;
        this.searchCache = searchCache;
        logger.info("WebSearchService initialized with provider: {}", searchProvider.getProviderName());
    }

    /**
     * Executes a web search with caching and validation.
     *
     * @param query      Search query (must not be null/blank)
     * @param maxResults Maximum results requested; capped at configured limit
     * @return           List of search results (may be empty, never null)
     * @throws SearchException if validation fails or the provider is unavailable
     */
    public List<SearchResult> search(String query, int maxResults) throws SearchException {
        // ── Validation ────────────────────────────────────────────────────────
        if (query == null || query.isBlank()) {
            throw new SearchException("Search query cannot be empty.");
        }

        String trimmedQuery = query.trim();

        if (trimmedQuery.length() > maxQueryLength) {
            logger.warn("Query truncated from {} to {} chars", trimmedQuery.length(), maxQueryLength);
            trimmedQuery = trimmedQuery.substring(0, maxQueryLength);
        }

        // Enforce hard cap — AI might request 1000 results; cap to safe limit
        int effectiveMax = Math.max(1, Math.min(maxResults, maxResultsCap));
        if (effectiveMax != maxResults) {
            logger.info("max_results capped from {} to {}", maxResults, effectiveMax);
        }

        // ── Cache check ──────────────────────────────────────────────────────
        Optional<List<SearchResult>> cached = searchCache.get(trimmedQuery);
        if (cached.isPresent()) {
            return cached.get();
        }

        // ── Provider call ────────────────────────────────────────────────────
        try {
            logger.info("Executing web search: provider={}, max_results={}", 
                        searchProvider.getProviderName(), effectiveMax);
            List<SearchResult> results = searchProvider.search(trimmedQuery, effectiveMax);

            if (results.isEmpty()) {
                logger.info("Search returned 0 results for query");
                return Collections.emptyList();
            }

            // ── Cache store ──────────────────────────────────────────────────
            searchCache.put(trimmedQuery, results);
            return results;

        } catch (SearchException e) {
            // Re-throw typed exceptions as-is (already safe)
            throw e;
        } catch (Exception e) {
            logger.error("Unexpected error in WebSearchService: {}", e.getMessage());
            throw new SearchException("Web search is currently unavailable. Please try again shortly.");
        }
    }

    /**
     * Convenience overload using the default max results.
     */
    public List<SearchResult> search(String query) throws SearchException {
        return search(query, DEFAULT_MAX_RESULTS);
    }
}
