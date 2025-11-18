package com.questgpt.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.ShopEvent;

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
    
    /**
     * Find all shop visits for a session
     */
    List<ShopEvent> findByGameSession(GameSession gameSession);
}

