package com.questgpt.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.FightCommand;
import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.entity.BattleEvent;
import com.questgpt.backend.entity.Enemy;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Position;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.BattleEventRepository;
import com.questgpt.backend.repository.EnemyRepository;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ShopEventRepository;

@SpringBootTest
@Transactional
class FightServiceTest {

    @Autowired
    private FightService fightService;

    @Autowired
    private GameSessionRepository sessionRepo;

    @Autowired
    private EnemyRepository enemyRepo;
    
    @Autowired
    private ShopEventRepository shopRepo;
    
    @Autowired
    private BattleEventRepository battleRepo;

    private GameSession testSession;

    @BeforeEach
    void setUp() {
        // Create a test game session
        testSession = new GameSession();
        testSession.setSessionToken("test-token-123");
        testSession.setPlayerName("Test Player");
        testSession.setBuildType(GameSession.BuildType.BALANCED);
        testSession.setLevel(1);
        testSession.setCurrentHp(100);
        testSession.setMaxHp(100);
        testSession.setCurrentStamina(100);
        testSession.setMaxStamina(100);
        testSession.setDamage(10);
        testSession.setSpeed(12);
        testSession.setCoins(50);
        testSession.setCurrentPhase(GameSession.GamePhase.FIGHT);
        testSession = sessionRepo.save(testSession);
    }

    @Test
    void testSpawnEnemy() {
        // Spawn enemy for level 1 player
        Enemy enemy = fightService.spawnEnemy(testSession);

        // Verify enemy was created with appropriate stats
        assertNotNull(enemy);
        assertNotNull(enemy.getId());
        assertEquals("Level 1 Monster", enemy.getName());
        assertEquals(85, enemy.getHp());    // 70 + (1 * 15)
        assertEquals(17, enemy.getDamage()); // 14 + (1 * 3)
        assertEquals(25, enemy.getCoins()); // 20 + (1 * 5)
    }

    @Test
    void testEnemyStatsScaleWithLevel() {
        // Set player to level 5
        testSession.setLevel(5);
        testSession = sessionRepo.save(testSession);

        // Spawn enemy for level 5 player
        Enemy enemy = fightService.spawnEnemy(testSession);

        // Verify enemy stats scale with player level
        assertEquals("Level 5 Monster", enemy.getName());
        assertEquals(145, enemy.getHp());   // 70 + (5 * 15)
        assertEquals(29, enemy.getDamage()); // 14 + (5 * 3)
        assertEquals(45, enemy.getCoins()); // 20 + (5 * 5)
    }

    @Test
    void testSessionCleanupOnDefeat() {
        // 1. Setup related entities
        
        // Enemy (without stamina and speed fields)
        Enemy enemy = new Enemy("Killer", 100, 200, 100, testSession);
        enemy.setEnemyPosition(Position.CENTER); // Set enemy position to CENTER
        enemy = enemyRepo.save(enemy);

        // Shop Event
        ShopEvent shop = new ShopEvent(testSession, "Merchant", "Desc", "GENERAL");
        shop = shopRepo.save(shop);
        
        // Battle Event (previous battle)
        BattleEvent battle = new BattleEvent(testSession, enemy, 10, 10, true, 10);
        battleRepo.save(battle);
        
        // 2. Setup Session for defeat
        // Set player HP to 0 so defeat is detected immediately after battle turn
        // The battle turn will process, but since HP is already 0 or will be <= 0,
        // the defeat check should trigger regardless of enemy action
        testSession.setCurrentHp(0);
        testSession.setPlayerPosition(Position.CENTER);
        testSession = sessionRepo.save(testSession);
        
        FightCommand command = new FightCommand(FightCommand.FightAction.ATTACK, Position.CENTER);
        
        // 3. Execute
        SessionView result = fightService.handleFightAction(testSession.getSessionToken(), command);
        
        // 4. Assert
        assertEquals("GAME_OVER", result.getPhase());
        
        // Check that we got the defeat message
        boolean hasDefeatMessage = result.getMessages().stream()
            .anyMatch(m -> m.contains("DEFEATED"));
        assertTrue(hasDefeatMessage, "Should contain defeat message");
        
        // Verify cleanup
        assertTrue(sessionRepo.findBySessionToken(testSession.getSessionToken()).isEmpty(), "Session should be deleted");
        assertTrue(enemyRepo.findByGameSession(testSession).isEmpty(), "Enemies should be deleted");
        assertTrue(shopRepo.findByGameSession(testSession).isEmpty(), "Shop events should be deleted");
        assertTrue(battleRepo.findByGameSessionOrderByBattleTimeDesc(testSession).isEmpty(), "Battle events should be deleted");
    }
}
