package com.questgpt.backend.repository;

import com.questgpt.backend.entity.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import com.questgpt.backend.entity.GameSession;
import java.util.List;

/**
 * Jpa Repository interface for InventoryItem entities.
 * Provides methods inherited from JpaRepository for CRUD operations.
 * Provides custom method to find inventory items by GameSession.
 */
public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {
    /** 
     * Custom method to find allinventory items by GameSession
     * Spring Data JPA will automatically implement this method
     * 
     * @param gameSession the GameSession to filter inventory items
     * @return List of InventoryItem associated with the given GameSession
     */
    List<InventoryItem> findByGameSession(GameSession gameSession);
}