package com.questgpt.backend.repository;

import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.entity.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

/**
 * JPA Repository interface for ShopEvent entities.
 * Provides CRUD operations and custom queries for shop visit history
 */
@Repository
public interface ShopEventRepository extends JpaRepository<ShopEvent, Long> {
    /**
     * Find all shop visits for a session, ordered by most recent first
     */
    List<ShopEvent> findByGameSessionOrderByVisitTimeDesc(GameSession gameSession);
}

