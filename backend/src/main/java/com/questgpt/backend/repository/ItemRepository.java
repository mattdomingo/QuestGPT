package com.questgpt.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ShopEvent;

/**
 * JPA Repository interface for Item entities.
 * Provides CRUD operations and custom queries for items
 */
@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {
    /**
     * Find all items owned by a specific game session
     */
    List<Item> findByGameSession(GameSession gameSession);
    
    /**
     * Find items by session and equipped status
     */
    List<Item> findByGameSessionAndEquipped(GameSession gameSession, Boolean equipped);
    
    /**
     * Find all items purchased in a specific shop event
     */
    List<Item> findByShopEvent(ShopEvent shopEvent);
}

