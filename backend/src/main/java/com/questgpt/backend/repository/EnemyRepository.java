package com.questgpt.backend.repository;

import com.questgpt.backend.entity.Enemy;
import com.questgpt.backend.entity.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

/**
 * JPA Repository interface for Enemy entities.
 * Provides CRUD operations and custom queries for enemies
 */
@Repository
public interface EnemyRepository extends JpaRepository<Enemy, Long> {
    /**
     * Find all enemies spawned in a specific game session
     */
    List<Enemy> findByGameSession(GameSession gameSession);
}

