/**
 * ActionCoordinatorService.java
 * 
 * Central orchestrator for all game action processing.
 * Routes parsed actions to appropriate service handlers based on intent.
 * 
 * Primary Purpose:
 * - Receive parsed action intents from controller
 * - Route FIGHT actions to FightService
 * - Route SHOP actions to StoreService
 * - Handle UNKNOWN actions with helpful error messages
 * - Return unified SessionView responses
 * - Provide single point of coordination for game logic flow
 * 
 * Architecture Role:
 * This service implements the "Action Service Layer" from ACTION_FLOW.md
 * It decouples the controller from specific action handlers, making it easy
 * to add new action types (STORY, INVENTORY, etc.) in the future.
 */

package com.questgpt.backend.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.util.ActionParser;
import com.questgpt.backend.util.ActionParser.ParsedAction;

@Service
public class ActionCoordinatorService {
    
    private static final Logger logger = LoggerFactory.getLogger(ActionCoordinatorService.class);
    
    private final FightService fightService;
    private final StoreService storeService;
    
    public ActionCoordinatorService(FightService fightService, StoreService storeService) {
        this.fightService = fightService;
        this.storeService = storeService;
    }
    
    /**
     * Process user action by parsing intent and routing to appropriate handler
     * 
     * @param sessionToken Player's session token
     * @param userInput Raw natural language input from player
     * @return SessionView with updated game state
     * @throws IllegalArgumentException if session is invalid or action fails
     */
    public SessionView processAction(String sessionToken, String userInput) {
        logger.info("Processing action for session {}: '{}'", sessionToken, userInput);
        
        // Parse user input to determine intent
        ParsedAction parsedAction = ActionParser.parse(userInput);
        
        // Route to appropriate handler based on intent
        return switch (parsedAction.getIntent()) {
            case FIGHT -> {
                logger.debug("Routing to FightService");
                yield fightService.handleFightAction(sessionToken, userInput);
            }
            case SHOP -> {
                logger.debug("Routing to StoreService");
                yield storeService.handleStoreAction(sessionToken, userInput);
            }
            case UNKNOWN -> {
                logger.warn("Unknown action intent for input: '{}'", userInput);
                throw new IllegalArgumentException(parsedAction.getUnknownMessage());
            }
        };
    }
    
    /**
     * Get available actions for current game phase (future enhancement)
     * This can be used to provide context-aware suggestions to the player
     * 
     * @param sessionToken Player's session token
     * @return List of available action suggestions
     */
    public List<String> getAvailableActions(String sessionToken) {
        // TODO: Implement phase-aware action suggestions
        return List.of(
            "Attack the enemy",
            "Visit the shop"
        );
    }
}

