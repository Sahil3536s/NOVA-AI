package com.nova.backend.memory.entity;

/**
 * Memory type classification for NOVA's persistent memory system (Stage 5).
 *
 * PREFERENCE    — User preferences (e.g. "prefers Java", "likes dark mode")
 * PERSONAL      — Personal information (e.g. name, occupation, education)
 * PROJECT       — Project-related knowledge (e.g. "building NOVA with Spring Boot")
 * CONVERSATION  — Useful facts surfaced from conversations
 */
public enum MemoryType {
    PREFERENCE,
    PERSONAL,
    PROJECT,
    CONVERSATION
}
