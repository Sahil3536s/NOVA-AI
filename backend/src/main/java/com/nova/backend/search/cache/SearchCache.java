package com.nova.backend.search.cache;

import com.nova.backend.search.model.SearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

/**
 * In-memory LRU cache for web search results.
 *
 * Purpose: Avoid redundant external API calls when the same query
 * is sent multiple times within a short window (e.g. repeated questions,
 * retries, or the agent accidentally calling the same search twice).
 *
 * Configuration (application.properties):
 *   search.cache.ttl-minutes=5
 *   search.cache.max-entries=100
 *
 * Thread-safety: All public methods are synchronized.
 *
 * The cache does NOT persist across backend restarts — intentional.
 * Web data is time-sensitive; a fresh restart should fetch fresh data.
 */
@Component
public class SearchCache {

    private static final Logger logger = LoggerFactory.getLogger(SearchCache.class);

    @Value("${search.cache.ttl-minutes:5}")
    private int ttlMinutes;

    @Value("${search.cache.max-entries:100}")
    private int maxEntries;

    /** Holds cached results with their expiry timestamp */
    private record CacheEntry(List<SearchResult> results, Instant expiresAt) {}

    /**
     * LRU-ordered map: eldest entry is automatically evicted when maxEntries is reached.
     * accessOrder=true → get() moves the entry to the end (most recently used).
     */
    private final Map<String, CacheEntry> cache = Collections.synchronizedMap(
        new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
                return size() > maxEntries;
            }
        }
    );

    /**
     * Returns cached results for this query if the entry exists and has not expired.
     *
     * @param query Raw query string (will be normalized)
     * @return Optional list of cached results
     */
    public synchronized Optional<List<SearchResult>> get(String query) {
        String key = normalize(query);
        CacheEntry entry = cache.get(key);

        if (entry == null) {
            return Optional.empty();
        }

        if (Instant.now().isAfter(entry.expiresAt())) {
            cache.remove(key);
            logger.debug("Cache entry expired for query key '{}'", key.substring(0, Math.min(key.length(), 30)));
            return Optional.empty();
        }

        logger.info("Cache HIT for search query (key='{}')", key.substring(0, Math.min(key.length(), 30)));
        return Optional.of(entry.results());
    }

    /**
     * Stores search results in the cache for this query.
     *
     * @param query   Raw query string (will be normalized)
     * @param results Results to cache (defensive copy is made)
     */
    public synchronized void put(String query, List<SearchResult> results) {
        String key = normalize(query);
        Instant expiresAt = Instant.now().plusSeconds((long) ttlMinutes * 60);
        cache.put(key, new CacheEntry(List.copyOf(results), expiresAt));
        logger.debug("Cached {} results for query key '{}' (TTL={}min)",
                results.size(), key.substring(0, Math.min(key.length(), 30)), ttlMinutes);
    }

    /** Removes all cache entries. */
    public synchronized void clear() {
        int size = cache.size();
        cache.clear();
        logger.info("SearchCache cleared ({} entries removed)", size);
    }

    /** Current number of (possibly stale) entries in the cache. */
    public synchronized int size() {
        return cache.size();
    }

    private String normalize(String query) {
        return query == null ? "" : query.trim().toLowerCase();
    }
}
