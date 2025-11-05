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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.questgpt.backend.dto.FightCommand;
import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.dto.StoreCommand;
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
                FightCommand fightCommand = parseFightCommand(userInput);
                yield fightService.handleFightAction(sessionToken, fightCommand);
            }
            case SHOP -> {
                logger.debug("Routing to StoreService");
                StoreCommand storeCommand = parseStoreCommand(userInput);
                yield storeService.handleStoreAction(sessionToken, storeCommand);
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
    
    /**
     * Parse natural language input into FightCommand
     * TODO: Enhance with more sophisticated NLP or LLM integration
     * 
     * @param input Natural language input from player
     * @return FightCommand with parsed action
     */
    private FightCommand parseFightCommand(String input) {
        String normalized = input.toLowerCase().trim();
        
        // Check for specific fight actions
        if (normalized.matches(".*(dodge|evade|avoid).*")) {
            return new FightCommand(FightCommand.FightAction.DODGE, null);
        } else if (normalized.matches(".*(rest|heal|recover|wait).*")) {
            return new FightCommand(FightCommand.FightAction.REST, null);
        } else if (normalized.matches(".*(switch|change|swap).*weapon.*")) {
            // Try to extract weapon ID if present
            Pattern weaponIdPattern = Pattern.compile("weapon\\s+(\\d+)");
            Matcher matcher = weaponIdPattern.matcher(normalized);
            Long weaponId = matcher.find() ? Long.parseLong(matcher.group(1)) : null;
            return new FightCommand(FightCommand.FightAction.SWITCH_WEAPON, weaponId);
        } else {
            // Default to ATTACK for fight intent
            return new FightCommand(FightCommand.FightAction.ATTACK, null);
        }
    }
    
    /**
     * Parse natural language input into StoreCommand
     * TODO: Enhance with more sophisticated NLP or LLM integration
     * 
     * @param input Natural language input from player
     * @return StoreCommand with parsed action
     */
    private StoreCommand parseStoreCommand(String input) {
        String normalized = input.toLowerCase().trim();
        
        // Check for specific store actions
        if (normalized.matches(".*(list|show|display|available).*items?.*")) {
            return new StoreCommand(StoreCommand.StoreAction.LIST, null);
        } else if (normalized.matches(".*(my|show|view).*(inventory|items).*")) {
            return new StoreCommand(StoreCommand.StoreAction.INVENTORY, null);
        } else if (normalized.matches(".*(sell).*")) {
            // Try to extract item ID if present
            Long itemId = extractItemId(normalized);
            return new StoreCommand(StoreCommand.StoreAction.SELL, itemId);
        } else if (normalized.matches(".*(leave|exit|done|finish|goodbye).*")) {
            return new StoreCommand(StoreCommand.StoreAction.DONE, null);
        } else if (normalized.matches(".*(buy|purchase|get).*")) {
            // Try to extract item ID if present
            Long itemId = extractItemId(normalized);
            return new StoreCommand(StoreCommand.StoreAction.BUY, itemId);
        } else {
            // Default to LIST for shop intent
            return new StoreCommand(StoreCommand.StoreAction.LIST, null);
        }
    }
    
    /**
     * Helper to extract item ID from natural language
     * Looks for patterns like "item 5" or "id 3"
     */
    private Long extractItemId(String input) {
        Pattern itemIdPattern = Pattern.compile("(?:item|id)\\s+(\\d+)");
        Matcher matcher = itemIdPattern.matcher(input);
        if (matcher.find()) {
            return Long.parseLong(matcher.group(1));
        }
        return null;
    }
}

