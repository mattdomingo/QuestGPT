/**
 * GameController.java
 * 
 * REST API controller for managing game session endpoints.
 * Handles HTTP requests for starting games and retrieving session state.
 * 
 * Primary Purpose:
 * - POST /api/game/start - Create new game session
 * - GET /api/game/session/{token} - Retrieve session by token
 * 
 * This controller provides the core session management API that enables:
 * - Player authentication via session tokens
 * - Game initialization with player choices
 * - Session state retrieval for game resumption
 * 
 * Endpoints:
 * 1. Start Game: Accept player name and build type, return session token
 * 2. Get Session: Validate token and return full game state
 */

package com.questgpt.backend.controller;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.questgpt.backend.dto.GameStartRequest;
import com.questgpt.backend.dto.GameStartResponse;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.service.SessionManagementService;
import com.questgpt.backend.service.SessionValidationService;

@RestController
@RequestMapping("/api/game")
public class GameController {
    
    private static final Logger logger = LoggerFactory.getLogger(GameController.class);
    
    private final SessionManagementService sessionService;
    private final SessionValidationService validationService;
    
    public GameController(SessionManagementService sessionService,
                         SessionValidationService validationService) {
        this.sessionService = sessionService;
        this.validationService = validationService;
    }
    
    /**
     * POST /api/game/start
     * 
     * Create a new game session for a player.
     * Generates a unique session token and initializes player stats
     * based on the chosen build type.
     * 
     * Request Body:
     * {
     *   "playerName": "Hero",
     *   "buildType": "Heavy"
     * }
     * 
     * Success Response (201 Created):
     * {
     *   "sessionToken": "xK7DpRw3vN8hF2mL9qT5bU1cY4zA6wE8",
     *   "playerName": "Hero",
     *   "buildType": "Heavy",
     *   "maxHp": 150,
     *   "currentHp": 150,
     *   "damage": 25,
     *   "speed": 5,
     *   "coins": 50
     * }
     * 
     * @param request GameStartRequest containing playerName and buildType
     * @return ResponseEntity with GameStartResponse and 201 status, or error status
     */
    @PostMapping("/start")
    public ResponseEntity<GameStartResponse> startGame(@RequestBody GameStartRequest request) {
        try {
            // Validate input
            if (request.getPlayerName() == null || request.getPlayerName().trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            
            if (request.getBuildType() == null || request.getBuildType().trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            
            // Convert buildType string to enum
            GameSession.BuildType buildType;
            try {
                buildType = GameSession.BuildType.valueOf(request.getBuildType());
            } catch (IllegalArgumentException e) {
                // Invalid build type
                return ResponseEntity.badRequest().build();
            }
            
            // Create new game session
            GameSession session = sessionService.createSession(
                request.getPlayerName(),
                buildType
            );
            
            // Build response with session data
            GameStartResponse response = new GameStartResponse(
                session.getSessionToken(),
                session.getPlayerName(),
                session.getBuildType().name(),
                session.getMaxHp(),
                session.getCurrentHp(),
                session.getDamage(),
                session.getSpeed(),
                session.getCoins()
            );
            
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
            
        } catch (Exception e) {
            // Log error and return 500
            logger.error("Error creating game session", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * GET /api/game/session/{token}
     * 
     * Retrieve a game session by its unique token.
     * Validates the token and returns the full game state if valid.
     * 
     * Success Response (200 OK):
     * {
     *   "id": 1,
     *   "sessionToken": "xK7DpRw3vN8hF2mL9qT5bU1cY4zA6wE8",
     *   "isActive": true,
     *   "playerName": "Hero",
     *   "buildType": "Heavy",
     *   "currentHp": 150,
     *   "maxHp": 150,
     *   "damage": 25,
     *   "speed": 5,
     *   "coins": 50,
     *   "currentPhase": "WELCOME",
     *   "level": 1,
     *   "enemiesDefeated": 0,
     *   "createdAt": "2024-10-27T10:30:00",
     *   "lastActiveAt": "2024-10-27T10:30:00",
     *   "expiresAt": "2024-10-28T10:30:00"
     * }
     * 
     * Error Response (401 Unauthorized):
     * Token is invalid, expired, or not found
     * 
     * @param token The unique session token
     * @return ResponseEntity with GameSession and 200 status, or 401 if invalid
     */
    @GetMapping("/session/{token}")
    public ResponseEntity<GameSession> getSession(@PathVariable("token") String token) {
        // Validate token and retrieve session
        Optional<GameSession> sessionOpt = validationService.validateAndGetSession(token);
        
        if (sessionOpt.isEmpty()) {
            // Token invalid, expired, or not found
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        // Token valid - return full session state
        return ResponseEntity.ok(sessionOpt.get());
    }
    
    /**
     * GET /api/game/sessions
     * 
     * Retrieve all game sessions (for testing/debugging purposes).
     * Returns all sessions from the database regardless of status.
     * 
     * Success Response (200 OK):
     * [
     *   {
     *     "id": 1,
     *     "sessionToken": "xK7DpRw3...",
     *     "playerName": "Hero",
     *     "buildType": "Heavy",
     *     ...
     *   },
     *   ...
     * ]
     * 
     * @return ResponseEntity with List of GameSession entities
     */
    @GetMapping("/sessions")
    public ResponseEntity<java.util.List<GameSession>> getAllSessions() {
        try {
            java.util.List<GameSession> sessions = sessionService.getAllSessions();
            return ResponseEntity.ok(sessions);
        } catch (Exception e) {
            logger.error("Error retrieving all sessions", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}

