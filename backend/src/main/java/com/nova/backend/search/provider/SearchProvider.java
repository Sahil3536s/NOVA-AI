package com.nova.backend.search.provider;

import com.nova.backend.search.exception.SearchException;
import com.nova.backend.search.model.SearchResult;

import java.util.List;

/**
 * Abstraction over a web search provider.
 *
 * This interface decouples the rest of NOVA from any specific search API.
 * Swap Tavily for Brave, SerpAPI, or DuckDuckGo by providing a new implementation
 * and updating the Spring bean — no other code changes required.
 */
public interface SearchProvider {

    /**
     * Executes a web search and returns a list of clean results.
     *
     * @param query      The search query string (non-null, non-blank)
     * @param maxResults Maximum number of results to return (1–10)
     * @return           Ordered list of search results (may be empty, never null)
     * @throws SearchException if the provider is unavailable or returns an error
     */
    List<SearchResult> search(String query, int maxResults) throws SearchException;

    /**
     * Human-readable name for this provider (used in logs).
     * e.g. "Tavily", "DuckDuckGo", "BraveSearch"
     */
    String getProviderName();
}
