package com.questgpt.backend.repository;

import com.questgpt.backend.entity.BattleEvent;
import com.questgpt.backend.entity.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

/**
 * JPA Repository interface for BattleEvent entities.
 * Provides CRUD operations and custom queries for battle history
 */
@Repository
public interface BattleEventRepository extends JpaRepository<BattleEvent, Long> {
    /**
     * Find all battles for a session, ordered by most recent first
     */
    List<BattleEvent> findByGameSessionOrderByBattleTimeDesc(GameSession gameSession);
}

