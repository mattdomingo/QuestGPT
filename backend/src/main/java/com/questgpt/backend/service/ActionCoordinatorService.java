/**
 * ActionCoordinatorService.java
 * 
 * Central orchestrator for all game action processing.
 * Routes parsed actions to appropriate service handlers based on intent.
 * Enhanced with directional combat parsing for LEFT, CENTER, RIGHT positioning.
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
 * to add new action types and handle phase-specific routing.
 */

package com.questgpt.backend.service;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.questgpt.backend.dto.FightCommand;
import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.dto.StoreCommand;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Position;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.util.ActionParser;
import com.questgpt.backend.util.ActionParser.ParsedAction;

@Service
public class ActionCoordinatorService {
    
    private static final Logger logger = LoggerFactory.getLogger(ActionCoordinatorService.class);
    
    private final FightService fightService;
    private final StoreService storeService;
    private final RewardService rewardService;
    private final StoryService storyService;
    private final GameSessionRepository sessionRepo;
    
    public ActionCoordinatorService(FightService fightService, 
                                   StoreService storeService,
                                   RewardService rewardService,
                                   StoryService storyService,
                                   GameSessionRepository sessionRepo) {
        this.fightService = fightService;
        this.storeService = storeService;
        this.rewardService = rewardService;
        this.storyService = storyService;
        this.sessionRepo = sessionRepo;
    }
    
    /**
     * Process user action by parsing intent and routing to appropriate handler
     * Now includes phase validation to ensure actions are appropriate for current game state
     * 
     * @param sessionToken Player's session token
     * @param userInput Raw natural language input from player
     * @return SessionView with updated game state
     * @throws IllegalArgumentException if session is invalid or action fails
     */
    public SessionView processAction(String sessionToken, String userInput) {
        logger.info("Processing action for session {}: '{}'", sessionToken, userInput);
        
        // 1. Get current session and check phase
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(sessionToken);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        GameSession.GamePhase currentPhase = session.getCurrentPhase();
        
        logger.debug("Current phase: {}", currentPhase);
        
        // 2. Handle GAME_OVER phase - delete session and return error
        if (currentPhase == GameSession.GamePhase.GAME_OVER) {
            logger.info("Session {} is in GAME_OVER phase. Deleting session.", sessionToken);
            sessionRepo.delete(session);
            throw new IllegalArgumentException("Game Over! Your session has ended. Please start a new game.");
        }
        
        // 3. Parse user input to determine intent
        ParsedAction parsedAction = ActionParser.parse(userInput);
        
        // 4. Route based on current phase and intent
        return routeByPhaseAndIntent(sessionToken, userInput, currentPhase, parsedAction);
    }
    
    /**
     * Route action to appropriate service based on current phase and parsed intent
     * Implements phase-specific restrictions and transitions
     */
    private SessionView routeByPhaseAndIntent(String sessionToken, String userInput, 
                                             GameSession.GamePhase phase, ParsedAction parsedAction) {
        
        switch (phase) {
            case WELCOME:
                // WELCOME phase: allow FIGHT or SHOP to transition to respective phases
                return switch (parsedAction.getIntent()) {
                    case FIGHT -> {
                        logger.debug("WELCOME -> FIGHT transition");
                        yield fightService.enterFight(sessionToken);
                    }
                    case SHOP -> {
                        logger.debug("WELCOME -> SHOP transition");
                        StoreCommand storeCommand = parseStoreCommand(userInput);
                        yield storeService.handleStoreAction(sessionToken, storeCommand);
                    }
                    case CONTINUE -> {
                        logger.warn("CONTINUE blocked in WELCOME phase");
                        throw new IllegalArgumentException("Type 'fight' to begin combat or 'shop' to visit the store.");
                    }
                    case UNKNOWN -> {
                        logger.warn("Unknown action in WELCOME phase");
                        throw new IllegalArgumentException("Type 'fight' to begin combat or 'shop' to visit the store.");
                    }
                };
                
            case SHOP:
                // SHOP phase: only process shop subcommands, block FIGHT and CONTINUE intents
                if (parsedAction.getIntent() == ActionParser.ActionIntent.FIGHT) {
                    throw new IllegalArgumentException("You cannot fight while in the shop. Type 'done' to exit first.");
                }
                if (parsedAction.getIntent() == ActionParser.ActionIntent.CONTINUE) {
                    throw new IllegalArgumentException("Type 'done' to exit the shop first.");
                }
                // Allow shop commands or treat other inputs as shop subcommands
                logger.debug("Processing SHOP phase action");
                StoreCommand storeCommand = parseStoreCommand(userInput);
                return storeService.handleStoreAction(sessionToken, storeCommand);
                
            case STORY:
                // STORY phase: continue-only path to fight
                return switch (parsedAction.getIntent()) {
                    case FIGHT, CONTINUE -> {
                        logger.debug("STORY -> FIGHT transition");
                        yield fightService.enterFight(sessionToken);
                    }
                    case SHOP, UNKNOWN -> {
                        logger.debug("Processing non-continue input in STORY phase");
                        yield storyService.handleStoryPhase(sessionToken, userInput);
                    }
                };
                
            case FIGHT:
                // FIGHT phase: process fight commands, block SHOP intent
                if (parsedAction.getIntent() == ActionParser.ActionIntent.SHOP) {
                    throw new IllegalArgumentException("You cannot visit the shop during combat!");
                }
                logger.debug("Processing FIGHT phase action");
                FightCommand fightCommand = parseFightCommand(userInput);
                return fightService.handleFightAction(sessionToken, fightCommand);
                
            case REWARD:
                // REWARD phase: allow FIGHT, CONTINUE, or SHOP intents for next action
                return switch (parsedAction.getIntent()) {
                    case FIGHT, CONTINUE -> {
                        logger.debug("REWARD -> FIGHT transition");
                        yield rewardService.handleRewardPhase(sessionToken, userInput);
                    }
                    case SHOP -> {
                        logger.debug("REWARD -> SHOP transition");
                        yield rewardService.handleRewardPhase(sessionToken, userInput);
                    }
                    case UNKNOWN -> {
                        logger.warn("Unknown action in REWARD phase");
                        throw new IllegalArgumentException(
                            "Unrecognized command. Type 'fight' to continue fighting or 'shop' to visit the merchant.");
                    }
                };
                
            case GAME_OVER:
                // This should be handled above, but include for completeness
                throw new IllegalArgumentException("Game Over! Please start a new game.");
                
            default:
                throw new IllegalStateException("Unknown game phase: " + phase);
        }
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
     * Only recognizes explicit fight action keywords to prevent accidental attacks
     * 
     * @param input Natural language input from player
     * @return FightCommand with parsed action (UNKNOWN if not recognized)
     */
    private FightCommand parseFightCommand(String input) {
        String normalized = input.toLowerCase().trim();
        
        // Extract direction from input
        Position direction = extractDirection(normalized);
        
        // Check for ATTACK action - must use explicit attack keywords
        if (normalized.matches(".*(attack|fight|hit|strike|slash|swing|punch|kick).*")) {
            return new FightCommand(FightCommand.FightAction.ATTACK, direction);
        }
        
        // Check for DODGE action
        if (normalized.matches(".*(dodge|evade|avoid|duck|sidestep).*")) {
            return new FightCommand(FightCommand.FightAction.DODGE, direction);
        }
        
        // Check for REST action (no direction needed)
        if (normalized.matches(".*(rest|heal|recover|wait|catch breath|breather).*")) {
            return new FightCommand(FightCommand.FightAction.REST, null);
        }
        
        // Unrecognized command - return UNKNOWN
        return new FightCommand(FightCommand.FightAction.UNKNOWN, null);
    }
    
    /**
     * Extract direction (LEFT, CENTER, RIGHT) from user input
     * Returns null if no direction found (will be handled by FightService validation)
     */
    private Position extractDirection(String input) {
        String normalized = input.toLowerCase().trim();
        
        // Check for LEFT
        if (normalized.contains("left") || normalized.contains("l")) {
            return Position.LEFT;
        }
        
        // Check for RIGHT
        if (normalized.contains("right") || normalized.contains("r")) {
            return Position.RIGHT;
        }
        
        // Check for CENTER (or variations)
        if (normalized.contains("center") || normalized.contains("centre") || 
            normalized.contains("middle") || normalized.contains("c")) {
            return Position.CENTER;
        }
        
        // No direction found
        return null;
    }
    
    /**
     * Parse natural language input into StoreCommand
     * Only BUY, SELL, LIST, and DONE commands are supported
     * 
     * @param input Natural language input from player
     * @return StoreCommand with parsed action (UNKNOWN if not recognized)
     */
    private StoreCommand parseStoreCommand(String input) {
        String normalized = input.toLowerCase().trim();
        
        // Check for specific store actions
        if (normalized.matches(".*(sell).*")) {
            // Try to extract item ID if present
            Long itemId = extractItemId(normalized);
            return new StoreCommand(StoreCommand.StoreAction.SELL, itemId);
        } else if (normalized.matches(".*(buy|purchase|get|upgrade).*")) {
            // Try to extract item index if present
            Long itemId = extractItemId(normalized);
            return new StoreCommand(StoreCommand.StoreAction.BUY, itemId);
        } else if (normalized.matches(".*(leave|exit|done|finish|goodbye|go|back).*")) {
            return new StoreCommand(StoreCommand.StoreAction.DONE, null);
        } else if (normalized.matches(".*(shop|enter|browse|view|list|inventory|show|items|look).*")) {
            return new StoreCommand(StoreCommand.StoreAction.LIST, null);
        } else {
            // Unrecognized command
            return new StoreCommand(StoreCommand.StoreAction.UNKNOWN, null);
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

