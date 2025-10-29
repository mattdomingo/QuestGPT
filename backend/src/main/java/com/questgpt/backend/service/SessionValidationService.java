/**
 * SessionValidationService.java
 * 
 * Service layer for validating game session tokens and managing session state.
 * Provides comprehensive validation logic including token existence,
 * session activity status, and expiration checks.
 * 
 * Primary Purpose:
 * - Validate session tokens before processing requests
 * - Check session active status and expiration
 * - Update session activity timestamps on valid access
 * - Provide security layer for session-based authentication
 * 
 * Validation Process:
 * 1. Check if token exists in database
 * 2. Verify session is marked as active
 * 3. Confirm session has not expired
 * 4. Update last active timestamp if valid
 * 5. Return session or empty Optional
 */

package com.questgpt.backend.service;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.repository.GameSessionRepository;

@Service
public class SessionValidationService {
    
    private final GameSessionRepository sessionRepository;
    
    public SessionValidationService(GameSessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }
    
    /**
     * Validate a session token and return the session if valid
     * 
     * This method performs comprehensive validation:
     * - Checks if token exists
     * - Verifies session is active
     * - Confirms session has not expired
     * - Updates last active timestamp
     * 
     * @param token The session token to validate
     * @return Optional containing the GameSession if valid, empty if invalid or expired
     */
    @Transactional
    public Optional<GameSession> validateAndGetSession(String token) {
        // Check for null or empty token
        if (token == null || token.trim().isEmpty()) {
            return Optional.empty();
        }
        
        // Look up session by token
        Optional<GameSession> sessionOpt = sessionRepository.findBySessionToken(token);
        
        if (sessionOpt.isEmpty()) {
            // Token doesn't exist in database
            return Optional.empty();
        }
        
        GameSession session = sessionOpt.get();
        
        // Check if session is marked as active
        if (Boolean.FALSE.equals(session.getIsActive())) {
            return Optional.empty();
        }
        
        // Check if session has expired
        if (session.getExpiresAt().isBefore(LocalDateTime.now())) {
            // Session expired - mark as inactive
            session.setIsActive(false);
            sessionRepository.save(session);
            return Optional.empty();
        }
        
        // Session is valid - update last active timestamp
        session.setLastActiveAt(LocalDateTime.now());
        sessionRepository.save(session);
        
        return Optional.of(session);
    }
}

