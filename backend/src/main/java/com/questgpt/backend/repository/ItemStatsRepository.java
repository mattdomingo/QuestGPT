package com.questgpt.backend.repository;

import com.questgpt.backend.entity.ItemStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

/**
 * JPA Repository interface for ItemStats entities.
 * Provides CRUD operations and custom queries for item templates
 */
@Repository
public interface ItemStatsRepository extends JpaRepository<ItemStats, Long> {
    /**
     * Find item stats by level they were generated for
     */
    List<ItemStats> findByLevelGenerated(Integer level);
}

