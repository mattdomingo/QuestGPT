/**
 * GameSessionRepository.java
 * 
 * Spring Data JPA Repository interface for GameSession entity operations.
 * This interface provides automatic CRUD functionality and custom query methods
 * for managing game sessions in the database.
 * 
 * Primary Purpose:
 * - Provides database access methods for GameSession entities
 * - Automatically implements common CRUD operations
 * - Supports custom queries for token-based session lookup
 * - Enables efficient session management and validation
 * 
 * Available Methods:
 * - Inherited from JpaRepository: save, findById, findAll, delete, etc.
 * - Custom: findBySessionToken - lookup session by unique token
 * - Custom: findByIsActiveTrue - retrieve all active sessions
 */

package com.questgpt.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.questgpt.backend.entity.GameSession;

@Repository
public interface GameSessionRepository extends JpaRepository<GameSession, Integer> {
    
    /**
     * Find a game session by its unique session token
     * 
     * Spring Data JPA will generate the query implementation at runtime.
     * find -> SELECT
     * By -> FROM
     * SessionToken -> session_token
     * 
     * 
     * @param sessionToken The unique token identifying the session
     * @return Optional containing the GameSession if found, empty otherwise
     */
    Optional<GameSession> findBySessionToken(String sessionToken);
    
    /**
     * Find all active game sessions
     * 
     * @return List of all GameSession entities where isActive = true
     */
    List<GameSession> findByIsActiveTrue();
}

