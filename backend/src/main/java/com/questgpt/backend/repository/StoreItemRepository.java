package com.questgpt.backend.repository;

import com.questgpt.backend.entity.StoreItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Jpa Repository interface for StoreItem entities.
 * Provides methods inherited from JpaRepository for CRUD operations.
 * Provides custom method to find store item by item name.
 */
public interface StoreItemRepository extends JpaRepository<StoreItem, Long> {
    Optional<StoreItem> findByItemName(String itemName);
}

