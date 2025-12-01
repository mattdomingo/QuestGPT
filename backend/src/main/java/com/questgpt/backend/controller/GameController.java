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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.questgpt.backend.dto.ActionRequest;
import com.questgpt.backend.dto.ActionResponse;
import com.questgpt.backend.dto.GameStartRequest;
import com.questgpt.backend.dto.GameStartResponse;
import com.questgpt.backend.dto.NaturalLanguageRequest;
import com.questgpt.backend.dto.NaturalLanguageResponse;
import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.service.ActionCoordinatorService;
import com.questgpt.backend.service.SessionManagementService;
import com.questgpt.backend.service.SessionValidationService;
import com.questgpt.backend.util.NaturalLanguageParser;

@RestController
@RequestMapping("/api/game")
public class GameController {
    
    private static final Logger logger = LoggerFactory.getLogger(GameController.class);
    
    private final SessionManagementService sessionService;
    private final SessionValidationService validationService;
    private final ActionCoordinatorService actionCoordinator;
    
    public GameController(SessionManagementService sessionService,
                         SessionValidationService validationService,
                         ActionCoordinatorService actionCoordinator) {
        this.sessionService = sessionService;
        this.validationService = validationService;
        this.actionCoordinator = actionCoordinator;
    }
    
    
    /**
     * GET /api/game/session/{token}
     * 
     * Retrieve a game session by its unique token.
     * Validates the token and returns the full game state as SessionView if valid.
     * 
     * Success Response (200 OK):
     * {
     *   "sessionToken": "xK7DpRw3vN8hF2mL9qT5bU1cY4zA6wE8",
     *   "phase": "FIGHT",
     *   "playerName": "Hero",
     *   "buildType": "Heavy",
     *   "currentHp": 120,
     *   "maxHp": 150,
     *   "damage": 25,
     *   "currentStamina": 80,
     *   "maxStamina": 100,
     *   "level": 1,
     *   "coins": 50,
     *   "enemyName": "Goblin Scout",
     *   "enemyHp": 45,
     *   "enemyDamage": 10,
     *   "npcName": null,
     *   "npcDescription": null,
     *   "inventory": [...],
     *   "storeItems": [],
     *   "messages": ["You're in combat with Goblin Scout!", "Enemy HP: 45 | Your HP: 120"]
     * }
     * 
     * Error Response (401 Unauthorized):
     * Token is invalid, expired, or not found
     * 
     * @param token The unique session token
     * @return ResponseEntity with SessionView and 200 status, or 401 if invalid
     */
    @GetMapping("/session/{token}")
    public ResponseEntity<SessionView> getSession(@PathVariable("token") String token) {
        // Validate token and retrieve session
        Optional<GameSession> sessionOpt = validationService.validateAndGetSession(token);
        
        if (sessionOpt.isEmpty()) {
            // Token invalid, expired, or not found
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        // Token valid - build complete SessionView with all game context
        GameSession session = sessionOpt.get();
        SessionView sessionView = sessionService.buildSessionView(session);
        
        logger.info("Session loaded: player={}, phase={}", session.getPlayerName(), session.getCurrentPhase());
        
        return ResponseEntity.ok(sessionView);
    }
    
    /**
     * DELETE /api/game/session/{token}
     * 
     * Delete a game session and all associated data by its unique token.
     * Uses sessionManagementService.cleanupSession to properly delete:
     * - BattleEvents
     * - ShopEvents
     * - Enemies
     * - GameSession
     * 
     * Success Response (204 No Content):
     * Session successfully deleted
     * 
     * Error Response (404 Not Found):
     * Session token not found
     * 
     * @param token The unique session token to delete
     * @return ResponseEntity with 204 status on success, 404 if not found
     */
    @DeleteMapping("/session/{token}")
    public ResponseEntity<Void> deleteSession(@PathVariable("token") String token) {
        Optional<GameSession> sessionOpt = validationService.validateAndGetSession(token);
        
        if (sessionOpt.isEmpty()) {
            logger.warn("Attempted to delete non-existent session: {}", token);
            return ResponseEntity.notFound().build();
        }
        
        GameSession session = sessionOpt.get();
        logger.info("Deleting session: player={}, token={}", session.getPlayerName(), token);
        
        sessionService.cleanupSession(session);
        
        logger.info("Session deleted successfully: {}", token);
        return ResponseEntity.noContent().build();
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
    /**
     * POST /api/game/start-natural
     * 
     * Create a new game session from natural language input.
     * Supports multi-step initialization:
     * - Step 1: Ask for player name
     * - Step 2: Ask for build type
     * - Complete: Create session with both values
     * 
     * @param request Natural language input from user (may include previousName from step 1)
     * @return Response with game data, partial data (asking for next step), or error message
     */
    @PostMapping("/start-natural")
    public ResponseEntity<NaturalLanguageResponse> startGameFromNaturalLanguage(
            @RequestBody NaturalLanguageRequest request) {
        
        try {
            if (request.getUserInput() == null || request.getUserInput().trim().isEmpty()) {
                NaturalLanguageResponse errorResponse = new NaturalLanguageResponse(
                    "Please tell me your name to begin your adventure!",
                    null, null, "name"
                );
                return ResponseEntity.badRequest().body(errorResponse);
            }
            
            String userInput = request.getUserInput().trim();
            String previousName = request.getPreviousName();
            
            // If we have a previous name from step 1, we're in step 2 (build selection)
            if (previousName != null && !previousName.isEmpty()) {
                // Try to parse build type from current input
                GameSession.BuildType buildType = NaturalLanguageParser.parseBuildOnly(userInput);
                
                if (buildType == null) {
                    // Build type not found, ask again
                    NaturalLanguageResponse response = new NaturalLanguageResponse(
                        "I didn't recognize that build type. Please choose: Heavy, Light, or Balanced.",
                        previousName, null, "build"
                    );
                    return ResponseEntity.badRequest().body(response);
                }
                
                // We have both name and build - create the session
                GameSession session = sessionService.createSession(previousName, buildType);
                
                GameStartResponse gameData = new GameStartResponse(
                    session.getSessionToken(),
                    session.getPlayerName(),
                    session.getBuildType().name(),
                    session.getMaxHp(),
                    session.getCurrentHp(),
                    session.getDamage(),
                    session.getSpeed(),
                    session.getCoins(),
                    session.getCurrentPhase().name(),
                    session.getLevel(),
                    session.getEnemiesDefeated()
                );
                
                NaturalLanguageResponse response = new NaturalLanguageResponse(gameData);
                logger.info("Natural language session created: player={}, build={}", 
                        previousName, buildType);
                
                return ResponseEntity.status(HttpStatus.CREATED).body(response);
            }
            
            // Step 1: We're looking for a name (and possibly build type too)
            NaturalLanguageParser.ParseResult parsed = NaturalLanguageParser.parse(userInput);
            
            // If both name and build are found, create the session immediately
            if (parsed.isValid()) {
                GameSession session = sessionService.createSession(
                    parsed.getPlayerName(),
                    parsed.getBuildType()
                );
                
                GameStartResponse gameData = new GameStartResponse(
                    session.getSessionToken(),
                    session.getPlayerName(),
                    session.getBuildType().name(),
                    session.getMaxHp(),
                    session.getCurrentHp(),
                    session.getDamage(),
                    session.getSpeed(),
                    session.getCoins(),
                    session.getCurrentPhase().name(),
                    session.getLevel(),
                    session.getEnemiesDefeated()
                );
                
                NaturalLanguageResponse response = new NaturalLanguageResponse(gameData);
                logger.info("Natural language session created: player={}, build={}", 
                        parsed.getPlayerName(), parsed.getBuildType());
                
                return ResponseEntity.status(HttpStatus.CREATED).body(response);
            }
            
            // Only name found - ask for build type (step 2)
            if (parsed.getPlayerName() != null) {
                NaturalLanguageResponse response = new NaturalLanguageResponse(
                    "Nice to meet you, " + parsed.getPlayerName() + "! Now choose your build type:\n\n" +
                    "• Heavy: High HP, High Damage, Slow\n" +
                    "• Light: Low HP, Low Damage, Fast\n" +
                    "• Balanced: Moderate HP, Damage, and Speed",
                    parsed.getPlayerName(), null, "build"
                );
                return ResponseEntity.ok(response);
            }
            
            // Try to parse just a simple name (for inputs like just "Hero")
            String simpleName = NaturalLanguageParser.parseNameOnly(userInput);
            if (simpleName != null) {
                NaturalLanguageResponse response = new NaturalLanguageResponse(
                    "Nice to meet you, " + simpleName + "! Now choose your build type:\n\n" +
                    "• Heavy: High HP, High Damage, Slow\n" +
                    "• Light: Low HP, Low Damage, Fast\n" +
                    "• Balanced: Moderate HP, Damage, and Speed",
                    simpleName, null, "build"
                );
                return ResponseEntity.ok(response);
            }
            
            // Nothing parseable - ask for name
            NaturalLanguageResponse response = new NaturalLanguageResponse(
                "I couldn't understand that. Please tell me your name (e.g., 'My name is Hero' or just 'Hero').",
                null, null, "name"
            );
            return ResponseEntity.badRequest().body(response);
            
        } catch (Exception e) {
            logger.error("Error in natural language game start", e);
            NaturalLanguageResponse errorResponse = new NaturalLanguageResponse(
                "Something went wrong. Please try again."
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

     /**
      * old start game endpoint, just use for testing later (does same thing just with button)
      * @param request GameStartRequest containing playerName and buildType
      * @return ResponseEntity with GameStartResponse and 201 status, or error status
      * @deprecated Use startGameFromNaturalLanguage instead
     */
    @Deprecated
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
                session.getCoins(),
                session.getCurrentPhase().name(),
                session.getLevel(),
                session.getEnemiesDefeated()
            );
            
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
            
        } catch (Exception e) {
            // Log error and return 500
            logger.error("Error creating game session", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * POST /api/game/action
     * 
     * Process player action during gameplay (fight, shop, etc.)
     * Parses natural language input to determine intent and routes to appropriate handler.
     * 
     * Request Body:
     * {
     *   "sessionToken": "xK7DpRw3vN8hF2mL9qT5bU1cY4zA6wE8",
     *   "userInput": "attack the enemy"
     * }
     * 
     * Success Response (200 OK):
     * {
     *   "sessionView": {
     *     "sessionToken": "xK7DpRw3...",
     *     "phase": "FIGHT",
     *     "playerName": "Hero",
     *     "currentHp": 120,
     *     "maxHp": 150,
     *     "damage": 25,
     *     "coins": 70,
     *     "enemyName": "Goblin Scout",
     *     "enemyHp": 30,
     *     "inventory": [...],
     *     "storeItems": [],
     *     "messages": ["You strike Goblin Scout for 25 damage!"]
     *   },
     *   "errorMessage": null
     * }
     * 
     * Error Response (400 Bad Request):
     * {
     *   "sessionView": null,
     *   "errorMessage": "I don't understand that action. Try 'attack' to fight or 'shop' to visit the store."
     * }
     * 
     * Error Response (401 Unauthorized):
     * Invalid or expired session token
     * 
     * @param request ActionRequest with sessionToken and userInput
     * @return ResponseEntity with ActionResponse containing SessionView
     */
    @PostMapping("/action")
    public ResponseEntity<ActionResponse> processAction(@RequestBody ActionRequest request) {
        try {
            // Validate input
            if (request.getSessionToken() == null || request.getSessionToken().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(ActionResponse.error("Session token is required"));
            }
            
            if (request.getUserInput() == null || request.getUserInput().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(ActionResponse.error("User input is required"));
            }
            
            // Validate session exists and is active
            Optional<GameSession> sessionOpt = validationService.validateAndGetSession(request.getSessionToken());
            if (sessionOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ActionResponse.error("Invalid or expired session"));
            }
            
            // Process action through coordinator
            SessionView sessionView = actionCoordinator.processAction(
                request.getSessionToken(), 
                request.getUserInput()
            );
            
            logger.info("Action processed successfully for session: {}", request.getSessionToken());
            
            return ResponseEntity.ok(ActionResponse.success(sessionView));
            
        } catch (IllegalArgumentException e) {
            // Handle validation errors (unknown action, invalid input, etc.)
            logger.warn("Action validation error: {}", e.getMessage());
            return ResponseEntity.badRequest()
                .body(ActionResponse.error(e.getMessage()));
                
        } catch (Exception e) {
            // Handle unexpected errors
            logger.error("Error processing action", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ActionResponse.error("An error occurred while processing your action"));
        }
    }
}