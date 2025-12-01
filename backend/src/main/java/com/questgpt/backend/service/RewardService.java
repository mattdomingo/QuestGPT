package com.questgpt.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.dto.StoreCommand;
import com.questgpt.backend.entity.BattleEvent;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.repository.BattleEventRepository;
import com.questgpt.backend.repository.GameSessionRepository;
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
    private final BattleEventRepository battleRepo;
    private final StoreService storeService;
    private final FightService fightService;
    
    public RewardService(GameSessionRepository sessionRepo,
                         BattleEventRepository battleRepo,
                         StoreService storeService, FightService fightService) {
        this.sessionRepo = sessionRepo;
        this.battleRepo = battleRepo;
        this.storeService = storeService;
        this.fightService = fightService;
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
        
        ActionParser.ParsedAction parsedAction = ActionParser.parse(userInput);
        ActionIntent intent = parsedAction.getIntent();
        
        if (intent == ActionIntent.FIGHT || intent == ActionIntent.CONTINUE) {
            return fightService.enterFight(token);
        }
        
        if (intent == ActionIntent.SHOP) {
            return storeService.handleStoreAction(token, new StoreCommand());
        }
        
        // Get coins earned from the most recent battle
        List<BattleEvent> battles = battleRepo.findByGameSessionOrderByBattleTimeDesc(session);
        Integer lastCoins = battles.isEmpty() ? null : battles.get(0).getCoinsEarned();
        int coinsEarned = lastCoins != null ? lastCoins : 0;
        
        List<String> messages = new ArrayList<>();
        messages.add("═════ Victory! You have defeated your enemy. ═════");
        messages.add("Coins earned: " + coinsEarned);
        messages.add("Enemies defeated: " + session.getEnemiesDefeated());
        messages.add("Current level: " + session.getLevel());
        messages.add("Type 'fight' to face another foe or 'shop' to visit the merchant.");
        
        return Mappers.toSessionView(session, messages, null, null);
    }
}

