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
 * RewardService.java
 * 
 * Service layer for handling reward phase after winning a fight
 * Displays victory rewards and allows player to choose next action
 */
@Service
public class RewardService {
    
    private final GameSessionRepository sessionRepo;
    private final ItemRepository itemRepo;
    private final StoreService storeService;
    
    public RewardService(GameSessionRepository sessionRepo, ItemRepository itemRepo,
                         StoreService storeService) {
        this.sessionRepo = sessionRepo;
        this.itemRepo = itemRepo;
        this.storeService = storeService;
    }
    
    /**
     * Handle reward phase - display victory info and transition based on user choice
     * 
     * @param token Session token for authentication
     * @param userInput User's command (should be "continue", "fight", or "shop")
     * @return SessionView with reward information and phase transition
     */
    @Transactional
    public SessionView handleRewardPhase(String token, String userInput) {
        // 1. Validate session and get GameSession
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(token);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        
        // 2. Parse user input to determine next action
        ActionParser.ParsedAction parsedAction = ActionParser.parse(userInput);
        ActionIntent intent = parsedAction.getIntent();
        
        List<String> messages = new ArrayList<>();
        
        // 3. Display reward information
        messages.add("Victory! You have defeated your enemy.");
        messages.add("Coins earned: " + session.getCoins());
        messages.add("Enemies defeated: " + session.getEnemiesDefeated());
        messages.add("Current level: " + session.getLevel());
        // TODO: Implement XP gained system and display XP rewards
        
        // 4. Handle phase transition based on user choice
        if (intent == ActionIntent.FIGHT || intent == ActionIntent.CONTINUE) {
            // Player wants to continue fighting
            messages.add("Prepare for your next battle!");
            session.setCurrentPhase(GameSession.GamePhase.FIGHT);
            sessionRepo.save(session);
        } else if (intent == ActionIntent.SHOP) {
            // Player wants to visit shop
            messages.add("Heading to the shop...");
            storeService.startNewShopVisit(session);
            session.setCurrentPhase(GameSession.GamePhase.SHOP);
            sessionRepo.save(session);
        } else {
            // Invalid command in reward phase
            messages.add("You can type 'continue' or 'fight' to continue battling, or 'shop' to visit the store.");
        }
        
        // 5. Return SessionView
        List<Item> inventory = itemRepo.findByGameSession(session);
        return Mappers.toSessionView(session, messages, inventory, new ArrayList<>(), null);
    }
}

