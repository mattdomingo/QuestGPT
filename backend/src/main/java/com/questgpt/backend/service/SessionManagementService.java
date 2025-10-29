/**
 * SessionManagementService.java
 * 
 * Service layer for managing game session lifecycle operations.
 * Handles creation, retrieval, and maintenance of player game sessions.
 * 
 * Primary Purpose:
 * - Create new game sessions with unique tokens
 * - Retrieve sessions by token
 * - Update session activity timestamps
 * - Provide business logic layer between controller and repository
 * 
 * Key Operations:
 * - Generate secure session tokens
 * - Initialize player stats based on build type
 * - Persist sessions to database
 * - Track session activity for expiration management
 */

package com.questgpt.backend.service;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.util.SessionTokenGenerator;

@Service
public class SessionManagementService {
    
    private final GameSessionRepository sessionRepository;
    
    public SessionManagementService(GameSessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }
    
    /**
     * Create a new game session
     * 
     * @param playerName Name chosen by the player
     * @param buildType Character build type (Heavy, Light, Balanced)
     * @return The created and persisted GameSession entity
     */
    @Transactional
    public GameSession createSession(String playerName, GameSession.BuildType buildType) {
        // Generate unique session token
        String token = SessionTokenGenerator.generateToken();
        
        // Create new session with player choices
        GameSession session = new GameSession(token, playerName, buildType);
        
        // Save to database
        return sessionRepository.save(session);
    }
    
    /**
     * Retrieve a game session by its token
     * 
     * @param token The unique session token
     * @return Optional containing the GameSession if found, empty otherwise
     */
    public Optional<GameSession> getSessionByToken(String token) {
        return sessionRepository.findBySessionToken(token);
    }
    
    /**
     * Update the last active timestamp for a session
     * Used to track session activity and prevent premature expiration
     * 
     * @param sessionId The ID of the session to update
     */
    @Transactional
    public void updateLastActive(Integer sessionId) {
        sessionRepository.findById(sessionId).ifPresent(session -> {
            session.setLastActiveAt(LocalDateTime.now());
            sessionRepository.save(session);
        });
    }
    
    /**
     * Retrieve all game sessions from the database
     * For testing and debugging purposes
     * 
     * @return List of all GameSession entities
     */
    public java.util.List<GameSession> getAllSessions() {
        return sessionRepository.findAll();
    }
}

