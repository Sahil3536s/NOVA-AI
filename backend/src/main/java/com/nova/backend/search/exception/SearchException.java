package com.nova.backend.search.exception;

/**
 * Typed exception for web search failures.
 *
 * Wraps provider-specific errors so callers never see raw HTTP details,
 * API keys, or stack traces from the external search provider.
 */
public class SearchException extends RuntimeException {

    public SearchException(String message) {
        super(message);
    }

    public SearchException(String message, Throwable cause) {
        super(message, cause);
    }
}
