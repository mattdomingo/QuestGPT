package com.questgpt.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import com.questgpt.backend.util.ActionParser;
import com.questgpt.backend.util.ActionParser.ActionIntent;
import com.questgpt.backend.util.Mappers;

/**
 * StoryService.java
 * 
 * Service layer for handling story/narrative phase between shop and fight
 * Provides narrative context and transitions to fight phase
 */
@Service
public class StoryService {
    
    private final GameSessionRepository sessionRepo;
    private final ItemRepository itemRepo;
    
    public StoryService(GameSessionRepository sessionRepo, ItemRepository itemRepo) {
        this.sessionRepo = sessionRepo;
        this.itemRepo = itemRepo;
    }
    
    /**
     * Handle story phase - display narrative and transition to fight on user command
     * 
     * @param token Session token for authentication
     * @param userInput User's command (should be "continue" or "fight" to continue)
     * @return SessionView with story text and phase transition
     */
    @Transactional
    public SessionView handleStoryPhase(String token, String userInput) {
        // 1. Validate session and get GameSession
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(token);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        
        // 2. Parse user input to determine action
        ActionParser.ParsedAction parsedAction = ActionParser.parse(userInput);
        ActionIntent intent = parsedAction.getIntent();
        
        List<String> messages = new ArrayList<>();
        
        // 3. Display story/narrative
        // TODO: Integrate LLM service to generate dynamic narrative based on player's journey
        messages.add("You step out of the shop, your new equipment feeling solid and reassuring.");
        messages.add("The path ahead is fraught with danger, but you are ready.");
        messages.add("In the distance, you sense a new challenge approaching...");
        
        // 4. Handle user action
        if (intent == ActionIntent.FIGHT || intent == ActionIntent.CONTINUE) {
            // Player wants to fight - transition to FIGHT phase
            messages.add("You steel yourself for battle!");
            session.setCurrentPhase(GameSession.GamePhase.FIGHT);
            sessionRepo.save(session);
        } else if (intent == ActionIntent.SHOP) {
            // Block shop commands in story phase
            messages.add("You cannot return to the shop right now. Type 'continue' or 'fight' to continue your journey.");
        } else {
            // Unknown command
            messages.add("Type 'continue' or 'fight' to face your next challenge.");
        }
        
        // 5. Return SessionView
        List<Item> inventory = itemRepo.findByGameSession(session);
        return Mappers.toSessionView(session, messages, inventory, new ArrayList<>(), null);
    }
}

