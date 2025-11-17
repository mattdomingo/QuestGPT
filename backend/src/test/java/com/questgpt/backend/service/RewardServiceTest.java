package com.questgpt.backend.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ShopEventRepository;

@SpringBootTest
@Transactional
class RewardServiceTest {

    @Autowired
    private RewardService rewardService;

    @Autowired
    private GameSessionRepository sessionRepo;

    @Autowired
    private ShopEventRepository shopRepo;

    @Test
    void testShopCommandCreatesNewShopEvent() {
        GameSession rewardSession = createRewardSession();
        int initialShopCount = shopRepo.findByGameSession(rewardSession).size();

        rewardService.handleRewardPhase(rewardSession.getSessionToken(), "shop");

        List<ShopEvent> visits = shopRepo.findByGameSessionOrderByVisitTimeDesc(rewardSession);
        assertEquals(initialShopCount + 1, visits.size(), "A fresh shop event should be created");

        GameSession updatedSession = sessionRepo.findById(rewardSession.getId()).orElseThrow();
        assertEquals(GameSession.GamePhase.SHOP, updatedSession.getCurrentPhase(), "Session should transition to SHOP phase");

        ShopEvent latestVisit = visits.get(0);
        assertNotNull(latestVisit.getNpcDescription(), "NPC description should be present");
        assertFalse(latestVisit.getNpcDescription().isBlank(), "NPC description should not be blank");
    }

    private GameSession createRewardSession() {
        GameSession session = new GameSession();
        session.setSessionToken("reward-token-123");
        session.setPlayerName("Reward Tester");
        session.setBuildType(GameSession.BuildType.BALANCED);
        session.setLevel(2);
        session.setCoins(75);
        session.setCurrentHp(100);
        session.setMaxHp(100);
        session.setDamage(18);
        session.setSpeed(10);
        session.setCurrentStamina(100);
        session.setMaxStamina(100);
        session.setCurrentPhase(GameSession.GamePhase.REWARD);
        return sessionRepo.save(session);
    }
}

