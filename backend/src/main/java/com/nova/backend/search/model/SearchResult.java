package com.nova.backend.search.model;

/**
 * A single web search result returned by the search provider.
 *
 * Fields are kept minimal and clean — no raw HTML, no noise.
 * This is what gets sent to Groq for synthesis and to the React frontend for source cards.
 */
public class SearchResult {

    /** Page title */
    private String title;

    /** Full canonical URL */
    private String url;

    /** Short, clean text snippet (1–3 sentences, HTML-stripped) */
    private String snippet;

    /** Human-readable domain name, e.g. "react.dev", "developer.mozilla.org" */
    private String source;

    public SearchResult() {}

    public SearchResult(String title, String url, String snippet, String source) {
        this.title = title;
        this.url = url;
        this.snippet = snippet;
        this.source = source;
    }

    public String getTitle()   { return title; }
    public void setTitle(String title)   { this.title = title; }

    public String getUrl()     { return url; }
    public void setUrl(String url)       { this.url = url; }

    public String getSnippet() { return snippet; }
    public void setSnippet(String snippet) { this.snippet = snippet; }

    public String getSource()  { return source; }
    public void setSource(String source) { this.source = source; }

    @Override
    public String toString() {
        return "SearchResult{title='" + title + "', source='" + source + "'}";
    }
}
