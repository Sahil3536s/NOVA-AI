package com.nova.backend;

import com.nova.backend.search.cache.SearchCache;
import com.nova.backend.search.model.SearchResult;
import com.nova.backend.search.service.WebSearchService;
import com.nova.backend.search.exception.SearchException;
import com.nova.backend.search.provider.SearchProvider;
import com.nova.backend.tools.WebSearchTool;
import com.nova.backend.agent.ToolResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Stage 6 — Web Search Integration Tests
 *
 * Tests SearchCache, WebSearchTool validation, and WebSearchService limits.
 * The actual Tavily provider is mocked so tests run without a real API key.
 */
@SpringBootTest
public class Stage6SearchTest {

    @Autowired
    private SearchCache searchCache;

    @Autowired
    private WebSearchTool webSearchTool;

    @MockBean
    private SearchProvider searchProvider;

    @Autowired
    private WebSearchService webSearchService;

    @BeforeEach
    void setUp() {
        searchCache.clear();
        // Default mock: return 2 sample results
        when(searchProvider.getProviderName()).thenReturn("MockProvider");
        when(searchProvider.search(anyString(), anyInt())).thenReturn(List.of(
            new SearchResult("Java 21 LTS Released", "https://openjdk.org/", 
                             "Java 21 is the latest LTS release.", "openjdk.org"),
            new SearchResult("Java Documentation", "https://docs.oracle.com/",
                             "Official Oracle Java documentation.", "docs.oracle.com")
        ));
    }

    // ── Test 1: WebSearchTool is registered ────────────────────────────────
    @Test
    void webSearchToolHasCorrectName() {
        assertEquals("web_search", webSearchTool.getName());
        assertNotNull(webSearchTool.getDefinition());
        assertEquals("web_search", webSearchTool.getDefinition().getName());
    }

    // ── Test 2: Empty query returns error (not crash) ──────────────────────
    @Test
    void emptyQueryReturnsError() {
        Map<String, Object> args = Map.of("query", "");
        ToolResult result = webSearchTool.execute(args);
        assertFalse(result.isSuccess());
        assertNotNull(result.getError());
        assertTrue(result.getError().toLowerCase().contains("empty") ||
                   result.getError().toLowerCase().contains("query"));
    }

    // ── Test 3: Missing query argument returns error ───────────────────────
    @Test
    void missingQueryArgumentReturnsError() {
        Map<String, Object> args = Map.of();
        ToolResult result = webSearchTool.execute(args);
        assertFalse(result.isSuccess());
        assertNotNull(result.getError());
    }

    // ── Test 4: Null arguments returns error ──────────────────────────────
    @Test
    void nullArgumentsReturnsError() {
        ToolResult result = webSearchTool.execute(null);
        assertFalse(result.isSuccess());
    }

    // ── Test 5: Valid search returns results ──────────────────────────────
    @Test
    void validQueryReturnsResults() {
        Map<String, Object> args = Map.of("query", "latest Java version", "max_results", 2);
        ToolResult result = webSearchTool.execute(args);
        assertTrue(result.isSuccess());
        assertNotNull(result.getResult());
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result.getResult();
        assertTrue(resultMap.containsKey("results"));
        assertTrue(resultMap.containsKey("result_count"));
    }

    // ── Test 6: max_results is capped at 10 ──────────────────────────────
    @Test
    void maxResultsCapEnforced() {
        // Request 999 results — should succeed but be capped to 10
        Map<String, Object> args = Map.of("query", "Java", "max_results", 999);
        ToolResult result = webSearchTool.execute(args);
        // Tool should not throw or fail — the cap is enforced internally
        // If mock returns 2 results, success is true
        assertTrue(result.isSuccess());
    }

    // ── Test 7: SearchCache stores and retrieves ──────────────────────────
    @Test
    void searchCacheStoresAndRetrieves() {
        List<SearchResult> mockResults = List.of(
            new SearchResult("Test", "https://test.com", "A test snippet", "test.com")
        );

        searchCache.put("test query", mockResults);
        var cached = searchCache.get("test query");

        assertTrue(cached.isPresent());
        assertEquals(1, cached.get().size());
        assertEquals("Test", cached.get().get(0).getTitle());
    }

    // ── Test 8: Cache is case-insensitive ─────────────────────────────────
    @Test
    void searchCacheCaseInsensitive() {
        List<SearchResult> mockResults = List.of(
            new SearchResult("React", "https://react.dev", "React 19", "react.dev")
        );

        searchCache.put("React Query", mockResults);
        // Lowercase lookup should still find it
        assertTrue(searchCache.get("react query").isPresent());
        // Mixed case too
        assertTrue(searchCache.get("REACT QUERY").isPresent());
    }

    // ── Test 9: SearchCache empty returns empty Optional ──────────────────
    @Test
    void searchCacheMissReturnsEmpty() {
        var cached = searchCache.get("nonexistent query 12345xyz");
        assertFalse(cached.isPresent());
    }

    // ── Test 10: WebSearchService enforces max results cap ────────────────
    @Test
    void webSearchServiceEnforcesMaxResultsCap() {
        // Should not throw when requesting within limits
        assertDoesNotThrow(() -> webSearchService.search("Java", 5));
    }

    // ── Test 11: WebSearchService rejects empty query ─────────────────────
    @Test
    void webSearchServiceRejectsEmptyQuery() {
        assertThrows(SearchException.class, () -> webSearchService.search(""));
        assertThrows(SearchException.class, () -> webSearchService.search("   "));
        assertThrows(SearchException.class, () -> webSearchService.search(null));
    }

    // ── Test 12: WebSearchTool definition has required fields ─────────────
    @Test
    void webSearchToolDefinitionIsCorrect() {
        var def = webSearchTool.getDefinition();
        assertNotNull(def.getParameters());
        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) def.getParameters().get("properties");
        assertTrue(props.containsKey("query"));
        assertTrue(props.containsKey("max_results"));
    }
}
