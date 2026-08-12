package com.nova.backend.memory.service;

import com.nova.backend.memory.dto.MemoryRequest;
import com.nova.backend.memory.dto.MemoryResponse;
import com.nova.backend.memory.entity.Memory;
import com.nova.backend.memory.entity.MemoryType;
import com.nova.backend.memory.repository.MemoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * MemoryService — Core memory logic for NOVA Stage 5.
 *
 * Responsibilities:
 * 1. CRUD operations on memories (via MemoryRepository).
 * 2. Detecting explicit memory/forget commands in user messages.
 * 3. Retrieving relevant memory context to prepend to AI requests.
 * 4. Duplicate prevention — update existing key instead of creating a new record.
 *
 * The service never exposes the repository to callers.
 * All public methods return DTOs or primitive types.
 */
@Service
public class MemoryService {

    private static final Logger logger = LoggerFactory.getLogger(MemoryService.class);

    // Maximum memories to include in one AI context block
    private static final int MAX_CONTEXT_MEMORIES = 8;

    // Patterns for saving a memory ("remember that X", "don't forget X", etc.)
    private static final List<Pattern> SAVE_PATTERNS = List.of(
        Pattern.compile("(?i)^(?:please )?remember (?:that )?(.+)$"),
        Pattern.compile("(?i)^(?:please )?don'?t forget (?:that )?(.+)$"),
        Pattern.compile("(?i)^(?:please )?keep in mind (?:that )?(.+)$"),
        Pattern.compile("(?i)^(?:please )?note (?:that )?(.+)$"),
        Pattern.compile("(?i)^my name is (.+)$"),
        Pattern.compile("(?i)^i(?:'m| am) (.+)$"),
        Pattern.compile("(?i)^i prefer (.+)$"),
        Pattern.compile("(?i)^i use (.+)$"),
        Pattern.compile("(?i)^i like (.+)$"),
        Pattern.compile("(?i)^i work (?:on|at|with) (.+)$"),
        Pattern.compile("(?i)^i(?:'m| am) (?:a |an )?(.+) student$"),
        Pattern.compile("(?i)^i(?:'m| am) (?:a |an )?(.+) developer$"),
        Pattern.compile("(?i)^(?:please )?save (?:the fact )?(?:that )?(.+)$")
    );

    // Patterns for deleting a specific memory
    private static final List<Pattern> DELETE_PATTERNS = List.of(
        Pattern.compile("(?i)^(?:please )?forget (?:that )?(?:i )?(.+)$"),
        Pattern.compile("(?i)^(?:please )?delete (?:my )?(?:stored )?memory (?:about |of )?(.+)$"),
        Pattern.compile("(?i)^(?:please )?remove (?:the )?memory (?:about |of |that )?(.+)$")
    );

    // Pattern for "forget everything" — CLEAR ALL
    private static final Pattern CLEAR_ALL_PATTERN =
        Pattern.compile("(?i)(?:forget|delete|clear|erase|remove) everything(?: you remember)?(?: about me)?$");

    // Confirmation phrase for the clear-all operation
    private static final Pattern CLEAR_CONFIRM_PATTERN =
        Pattern.compile("(?i)^yes,? forget everything$");

    // Stop words to exclude from keyword extraction
    private static final Set<String> STOP_WORDS = Set.of(
        "the", "a", "an", "is", "are", "was", "were", "i", "me", "my", "you",
        "your", "we", "our", "it", "its", "this", "that", "what", "how", "why",
        "when", "where", "who", "which", "and", "or", "but", "for", "of", "in",
        "to", "on", "at", "by", "with", "from", "be", "do", "have", "has",
        "would", "could", "should", "can", "will", "shall", "may", "might"
    );

    private final MemoryRepository repository;

    public MemoryService(MemoryRepository repository) {
        this.repository = repository;
    }

    // ═══════════════════════════════════════════════════════════════
    // CRUD OPERATIONS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Returns all memories sorted by importance (highest first).
     */
    @Transactional(readOnly = true)
    public List<MemoryResponse> getAllMemories() {
        return repository.findAllByOrderByImportanceDescUpdatedAtDesc()
                .stream()
                .map(MemoryResponse::from)
                .collect(Collectors.toList());
    }

    /**
     * Returns a single memory by ID.
     */
    @Transactional(readOnly = true)
    public Optional<MemoryResponse> getMemoryById(Long id) {
        return repository.findById(id).map(MemoryResponse::from);
    }

    /**
     * Searches memories by keyword (key or value field).
     */
    @Transactional(readOnly = true)
    public List<MemoryResponse> searchMemories(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllMemories();
        }
        return repository.searchByKeyword(keyword.trim())
                .stream()
                .map(MemoryResponse::from)
                .collect(Collectors.toList());
    }

    /**
     * Creates a new memory, or updates an existing one with the same key.
     * This prevents duplicates.
     */
    @Transactional
    public MemoryResponse createOrUpdateMemory(MemoryRequest request) {
        String normalizedKey = normalizeKey(request.getKey());

        Optional<Memory> existing = repository.findByKeyIgnoreCase(normalizedKey);

        Memory memory;
        if (existing.isPresent()) {
            // Update existing record (prevent duplicate)
            memory = existing.get();
            memory.setValue(request.getValue());
            memory.setType(request.getType());
            if (request.getImportance() != null) {
                memory.setImportance(request.getImportance());
            }
            logger.info("Updated existing memory [key={}]", normalizedKey);
        } else {
            // Create new record
            memory = new Memory(
                request.getType(),
                normalizedKey,
                request.getValue(),
                request.getImportance()
            );
            logger.info("Created new memory [key={}]", normalizedKey);
        }

        Memory saved = repository.save(memory);
        return MemoryResponse.from(saved);
    }

    /**
     * Updates an existing memory by ID.
     */
    @Transactional
    public Optional<MemoryResponse> updateMemory(Long id, MemoryRequest request) {
        return repository.findById(id).map(memory -> {
            if (request.getType() != null) memory.setType(request.getType());
            if (request.getKey() != null) memory.setKey(normalizeKey(request.getKey()));
            if (request.getValue() != null) memory.setValue(request.getValue());
            if (request.getImportance() != null) memory.setImportance(request.getImportance());
            return MemoryResponse.from(repository.save(memory));
        });
    }

    /**
     * Deletes a single memory by ID.
     * @return true if deleted, false if not found
     */
    @Transactional
    public boolean deleteMemory(Long id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            logger.info("Deleted memory [id={}]", id);
            return true;
        }
        return false;
    }

    /**
     * Clears ALL stored memories.
     * Requires explicit confirmation at the caller level.
     */
    @Transactional
    public int clearAllMemories() {
        long count = repository.count();
        repository.deleteAll();
        logger.info("Cleared all memories (count={})", count);
        return (int) count;
    }

    // ═══════════════════════════════════════════════════════════════
    // MEMORY DETECTION — intercepts user messages before AI call
    // ═══════════════════════════════════════════════════════════════

    /**
     * Detects whether a user message is an explicit memory command.
     *
     * Returns an Optional<String> with a user-facing confirmation message if
     * the message was a memory command (so the caller skips the AI call).
     * Returns Optional.empty() if this is a normal message.
     */
    public Optional<String> detectAndHandleMemoryCommand(String message) {
        if (message == null || message.isBlank()) {
            return Optional.empty();
        }

        String trimmed = message.trim();

        // 1. Confirmation for clearing everything
        if (CLEAR_CONFIRM_PATTERN.matcher(trimmed).matches()) {
            try {
                int count = clearAllMemories();
                return Optional.of("Done. I've cleared all " + count + " stored " +
                    (count == 1 ? "memory" : "memories") + " about you.");
            } catch (Exception e) {
                logger.error("Failed to clear all memories: {}", e.getMessage());
                return Optional.of("Sorry, I couldn't clear your memories right now. Please try again.");
            }
        }

        // 2. "Forget everything" → ask for confirmation
        if (CLEAR_ALL_PATTERN.matcher(trimmed).find()) {
            long count = repository.count();
            if (count == 0) {
                return Optional.of("I don't have any stored memories about you right now.");
            }
            return Optional.of("This will permanently delete all " + count + " stored " +
                (count == 1 ? "memory" : "memories") + " about you.\n" +
                "Reply **yes, forget everything** to confirm.");
        }

        // 3. Specific delete patterns ("forget that I prefer Java")
        for (Pattern pattern : DELETE_PATTERNS) {
            Matcher m = pattern.matcher(trimmed);
            if (m.matches()) {
                String subject = m.group(1).trim();
                return Optional.of(handleDeleteBySubject(subject));
            }
        }

        // 4. Save patterns ("remember that I prefer Java")
        for (Pattern pattern : SAVE_PATTERNS) {
            Matcher m = pattern.matcher(trimmed);
            if (m.matches()) {
                String content = m.group(1).trim();
                return Optional.of(handleSaveMemory(content, trimmed));
            }
        }

        return Optional.empty();
    }

    /**
     * Saves a memory from recognized content.
     *
     * IMPORTANT: The stored VALUE must be a full descriptive sentence (not just a bare word)
     * so Groq can understand it without extra context.
     * e.g. "User's name is Sahil" not just "Sahil"
     */
    private String handleSaveMemory(String content, String originalMessage) {
        try {
            MemoryType type = inferMemoryType(content, originalMessage);
            int importance = inferImportance(type);

            // Build a full descriptive sentence so Groq understands the memory in isolation
            String descriptiveValue = buildDescriptiveValue(content, originalMessage);

            // Build a stable, descriptive key for deduplication
            String key = buildStableKey(content, originalMessage);

            MemoryRequest req = new MemoryRequest(type, key, descriptiveValue, importance);
            MemoryResponse saved = createOrUpdateMemory(req);

            logger.info("Memory saved via chat: key='{}', value='{}', type={}",
                        saved.getKey(), saved.getValue(), saved.getType());
            return "Got it! I'll remember that — " + descriptiveValue + ".";

        } catch (Exception e) {
            logger.error("Failed to save memory from chat: {}", e.getMessage(), e);
            return "I tried to remember that, but something went wrong. Please try again.";
        }
    }

    /**
     * Converts a bare captured value into a full descriptive sentence so Groq understands it.
     * Examples:
     *   "Sahil" + "My name is Sahil"   → "User's name is Sahil"
     *   "Java" + "I prefer Java"        → "User prefers Java"
     *   "B.Tech student" + original     → "User is a B.Tech student"
     */
    private String buildDescriptiveValue(String content, String originalMessage) {
        String lower = originalMessage.toLowerCase().trim();

        // Name patterns
        if (lower.startsWith("my name is ")) {
            return "User's name is " + content;
        }
        // Preference patterns
        if (lower.startsWith("i prefer ")) {
            return "User prefers " + content;
        }
        if (lower.startsWith("i use ")) {
            return "User uses " + content;
        }
        if (lower.startsWith("i like ")) {
            return "User likes " + content;
        }
        // Work/project patterns
        if (lower.matches("i work (on|at|with) .+")) {
            return "User works " + originalMessage.substring("i work ".length()).trim();
        }
        // Student / developer identity
        if (lower.matches("i(?:'m| am) (?:a |an )?.+ student")) {
            return "User is a " + content + " student";
        }
        if (lower.matches("i(?:'m| am) (?:a |an )?.+ developer")) {
            return "User is a " + content + " developer";
        }
        // Generic "I am / I'm"
        if (lower.startsWith("i'm ") || lower.startsWith("i am ")) {
            return "User is " + content;
        }
        // Generic remember/don't forget → keep the original message as-is (it is already descriptive)
        if (lower.startsWith("remember ") || lower.startsWith("don't forget ") ||
            lower.startsWith("dont forget ") || lower.startsWith("please remember ") ||
            lower.startsWith("note that ") || lower.startsWith("keep in mind ") ||
            lower.startsWith("save ")) {
            // The captured content IS the complete fact already
            return content;
        }
        // Default: wrap it in a sentence
        return "User mentioned: " + content;
    }

    /**
     * Builds a stable deduplication key from the content and original message.
     * Uses well-known keys for common patterns (e.g. always "user_name" for name).
     */
    private String buildStableKey(String content, String originalMessage) {
        String lower = originalMessage.toLowerCase().trim();

        // Stable keys for common patterns
        if (lower.startsWith("my name is "))        return "user_name";
        if (lower.startsWith("i prefer "))           return normalizeKey("prefers_" + content);
        if (lower.startsWith("i use "))              return normalizeKey("uses_" + content);
        if (lower.startsWith("i like "))             return normalizeKey("likes_" + content);
        if (lower.matches("i(?:'m| am) .+ student")) return "user_education";
        if (lower.matches("i(?:'m| am) .+ developer")) return "user_role";
        if (lower.startsWith("i work "))             return "user_work";

        // Generic: use first meaningful keywords
        return generateKey(content, originalMessage);
    }

    /**
     * Deletes memories matching a subject keyword.
     */
    private String handleDeleteBySubject(String subject) {
        try {
            // Extract keywords and search
            String keyword = subject.replaceAll("(?i)^(i |my |the |that )", "").trim();
            List<Memory> found = repository.searchByKeyword(keyword);

            if (found.isEmpty()) {
                return "I don't have any stored memories matching \"" + keyword + "\".";
            }

            if (found.size() == 1) {
                repository.deleteById(found.get(0).getId());
                return "Done. I've forgotten: " + found.get(0).getValue() + ".";
            }

            // Multiple matches — delete the most relevant (highest importance, most recent)
            Memory toDelete = found.get(0);
            repository.deleteById(toDelete.getId());
            return "Done. I've forgotten: " + toDelete.getValue() + "." +
                   (found.size() > 1 ? " (" + (found.size() - 1) + " other related " +
                   "memories were kept)" : "");

        } catch (Exception e) {
            logger.error("Failed to delete memory by subject '{}': {}", subject, e.getMessage());
            return "I couldn't delete that memory right now. Please try again.";
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // MEMORY CONTEXT — builds context string for AI requests
    // ═══════════════════════════════════════════════════════════════

    /**
     * Retrieves relevant memories for a given user message and formats them
     * as a context string to prepend to the AI request.
     *
     * Strategy:
     * 1. ALWAYS include ALL PERSONAL memories (name, identity) — these are always relevant.
     * 2. Fill remaining slots with keyword-relevant memories.
     * 3. Fill any remaining slots with high-importance memories (importance >= 3).
     *
     * Returns an empty string if no memories exist or the memory system is unavailable.
     */
    public String getRelevantMemoryContext(String userMessage) {
        try {
            // Step 1: Always include PERSONAL memories (name, role, education)
            List<Memory> personal = repository.findByTypeOrderByImportanceDesc(MemoryType.PERSONAL);

            // Step 2: Find keyword-relevant memories (exclude already included personal)
            Set<Long> includedIds = personal.stream()
                    .map(Memory::getId)
                    .collect(Collectors.toSet());

            List<Memory> keywordRelevant = findRelevantMemories(userMessage).stream()
                    .filter(m -> !includedIds.contains(m.getId()))
                    .collect(Collectors.toList());

            // Step 3: Fill remaining slots with other high-importance memories
            Set<Long> allIncludedIds = new HashSet<>(includedIds);
            keywordRelevant.forEach(m -> allIncludedIds.add(m.getId()));

            int remainingSlots = MAX_CONTEXT_MEMORIES - personal.size() - keywordRelevant.size();
            List<Memory> fallback = Collections.emptyList();
            if (remainingSlots > 0) {
                fallback = repository.findAllByOrderByImportanceDescUpdatedAtDesc()
                        .stream()
                        .filter(m -> !allIncludedIds.contains(m.getId()) && m.getImportance() >= 3)
                        .limit(remainingSlots)
                        .collect(Collectors.toList());
            }

            // Combine: personal first, then relevant, then fallback
            List<Memory> toInclude = new ArrayList<>();
            toInclude.addAll(personal);
            toInclude.addAll(keywordRelevant);
            toInclude.addAll(fallback);

            if (toInclude.isEmpty()) {
                return "";
            }

            // Enforce hard cap
            if (toInclude.size() > MAX_CONTEXT_MEMORIES) {
                toInclude = toInclude.subList(0, MAX_CONTEXT_MEMORIES);
            }

            StringBuilder ctx = new StringBuilder();
            ctx.append("[Relevant memories about the user:\n");
            for (Memory m : toInclude) {
                ctx.append("- ").append(m.getValue()).append("\n");
            }
            ctx.append("]");

            logger.info("Built memory context with {} entries (personal={}, relevant={}, fallback={})",
                    toInclude.size(), personal.size(), keywordRelevant.size(), fallback.size());
            return ctx.toString();

        } catch (Exception e) {
            logger.warn("Memory context retrieval failed: {}. Continuing without memory.", e.getMessage());
            return "";
        }
    }

    /**
     * Finds memories relevant to the given message using keyword extraction.
     */
    private List<Memory> findRelevantMemories(String message) {
        List<String> keywords = extractKeywords(message);

        if (keywords.isEmpty()) {
            return Collections.emptyList();
        }

        // Use top-3 keywords for multi-keyword search
        String kw1 = keywords.size() > 0 ? keywords.get(0) : "";
        String kw2 = keywords.size() > 1 ? keywords.get(1) : kw1;
        String kw3 = keywords.size() > 2 ? keywords.get(2) : kw1;

        return repository.searchByMultipleKeywords(kw1, kw2, kw3);
    }

    // ═══════════════════════════════════════════════════════════════
    // HELPERS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Normalizes a key to lowercase_with_underscores.
     */
    private String normalizeKey(String key) {
        return key.trim().toLowerCase()
                  .replaceAll("[^a-z0-9\\s]", "")
                  .replaceAll("\\s+", "_");
    }

    /**
     * Generates a short deduplication key from the content.
     * First 3 meaningful words → joined with underscores.
     */
    private String generateKey(String content, String originalMessage) {
        // Try to extract a meaningful short key
        List<String> words = extractKeywords(content);
        if (!words.isEmpty()) {
            String key = String.join("_", words.subList(0, Math.min(3, words.size())));
            return normalizeKey(key);
        }
        // Fallback: first 40 chars normalized
        return normalizeKey(content.substring(0, Math.min(40, content.length())));
    }

    /**
     * Extracts meaningful keywords from a message (removes stop words, short words).
     */
    private List<String> extractKeywords(String text) {
        return Arrays.stream(text.toLowerCase().split("[\\s,;:.!?'\"]+"))
                .filter(w -> w.length() > 2)
                .filter(w -> !STOP_WORDS.contains(w))
                .distinct()
                .limit(5)
                .collect(Collectors.toList());
    }

    /**
     * Infers the memory type from the content/original message.
     */
    private MemoryType inferMemoryType(String content, String originalMessage) {
        String lower = (content + " " + originalMessage).toLowerCase();

        if (lower.contains("prefer") || lower.contains("like") || lower.contains("favorite") ||
            lower.contains("favourite") || lower.contains("use ") || lower.contains("mode")) {
            return MemoryType.PREFERENCE;
        }
        if (lower.contains("name is") || lower.contains("i am a") || lower.contains("i'm a") ||
            lower.contains("student") || lower.contains("developer") || lower.contains("engineer")) {
            return MemoryType.PERSONAL;
        }
        if (lower.contains("project") || lower.contains("building") || lower.contains("developing") ||
            lower.contains("working on") || lower.contains("framework") || lower.contains("language") ||
            lower.contains("nova") || lower.contains("app") || lower.contains("system")) {
            return MemoryType.PROJECT;
        }
        return MemoryType.CONVERSATION;
    }

    /**
     * Returns a default importance level based on memory type.
     */
    private int inferImportance(MemoryType type) {
        return switch (type) {
            case PERSONAL -> 4;
            case PREFERENCE -> 3;
            case PROJECT -> 3;
            case CONVERSATION -> 2;
        };
    }

    /**
     * Returns whether the memory system is currently available.
     */
    public boolean isAvailable() {
        try {
            repository.count();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
