package com.nova.backend.memory.repository;

import com.nova.backend.memory.entity.Memory;
import com.nova.backend.memory.entity.MemoryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for Memory entities.
 * DO NOT access this repository directly from controllers — use MemoryService.
 */
@Repository
public interface MemoryRepository extends JpaRepository<Memory, Long> {

    /**
     * Find all memories sorted by importance (highest first), then most recently updated.
     */
    List<Memory> findAllByOrderByImportanceDescUpdatedAtDesc();

    /**
     * Find memories by type, ordered by importance descending.
     */
    List<Memory> findByTypeOrderByImportanceDesc(MemoryType type);

    /**
     * Find a memory by its deduplication key (case-insensitive).
     */
    Optional<Memory> findByKeyIgnoreCase(String key);

    /**
     * Full-text keyword search across key and value fields.
     * Returns top results ordered by importance.
     */
    @Query("SELECT m FROM Memory m WHERE " +
           "LOWER(m.key) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(m.value) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "ORDER BY m.importance DESC, m.updatedAt DESC")
    List<Memory> searchByKeyword(@Param("keyword") String keyword);

    /**
     * Search for memories relevant to a message using multiple keywords.
     * Returns top results ordered by importance.
     */
    @Query("SELECT DISTINCT m FROM Memory m WHERE " +
           "LOWER(m.key) LIKE LOWER(CONCAT('%', :kw1, '%')) OR " +
           "LOWER(m.value) LIKE LOWER(CONCAT('%', :kw1, '%')) OR " +
           "LOWER(m.key) LIKE LOWER(CONCAT('%', :kw2, '%')) OR " +
           "LOWER(m.value) LIKE LOWER(CONCAT('%', :kw2, '%')) OR " +
           "LOWER(m.key) LIKE LOWER(CONCAT('%', :kw3, '%')) OR " +
           "LOWER(m.value) LIKE LOWER(CONCAT('%', :kw3, '%')) " +
           "ORDER BY m.importance DESC, m.updatedAt DESC")
    List<Memory> searchByMultipleKeywords(@Param("kw1") String kw1,
                                           @Param("kw2") String kw2,
                                           @Param("kw3") String kw3);
}
