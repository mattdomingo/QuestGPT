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
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ItemStats;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.BattleEventRepository;
import com.questgpt.backend.repository.EnemyRepository;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import com.questgpt.backend.repository.ItemStatsRepository;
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
    private ItemRepository itemRepo;
    
    @Autowired
    private ShopEventRepository shopRepo;
    
    @Autowired
    private BattleEventRepository battleRepo;

    @Autowired
    private ItemStatsRepository itemStatsRepo;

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
        assertEquals(60, enemy.getHp()); // 50 + (1 * 10)
        assertEquals(12, enemy.getDamage()); // 10 + (1 * 2)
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
        assertEquals(100, enemy.getHp()); // 50 + (5 * 10)
        assertEquals(20, enemy.getDamage()); // 10 + (5 * 2)
        assertEquals(45, enemy.getCoins()); // 20 + (5 * 5)
    }

    @Test
    void testSessionCleanupOnDefeat() {
        // 1. Setup related entities
        
        // Enemy
        Enemy enemy = new Enemy("Killer", 100, 100, 200, 100, 100, testSession);
        enemy = enemyRepo.save(enemy);

        // Shop Event
        ShopEvent shop = new ShopEvent(testSession, "Merchant", "Desc", "GENERAL");
        shop = shopRepo.save(shop);
        
        // Item (needs ItemStats)
        ItemStats stats = new ItemStats("Test Sword", "WEAPON", "Desc", 10, 0, 0, 0, 100, 1);
        stats = itemStatsRepo.save(stats);
        
        Item item = new Item(testSession, stats, 100);
        item.setShopEvent(shop);
        itemRepo.save(item);
        
        // Battle Event (previous battle)
        BattleEvent battle = new BattleEvent(testSession, enemy, 10, 10, true, 10);
        battleRepo.save(battle);
        
        // 2. Setup Session for defeat
        // Set HP to something low.
        // The logic is: player attacks -> deals damage -> if enemy alive -> enemy attacks -> player HP reduced.
        // If player HP <= 0 -> cleanup.
        
        // Enemy damage is 200. Player HP is 100.
        // Player attacks (10 damage). Enemy HP 100 -> 90. Enemy alive.
        // Enemy attacks (200 damage). Player HP 100 -> -100.
        // Player defeated.
        
        FightCommand command = new FightCommand(FightCommand.FightAction.ATTACK, null);
        
        // 3. Execute
        SessionView result = fightService.handleFightAction(testSession.getSessionToken(), command);
        
        // 4. Assert
        assertEquals("GAME_OVER", result.getPhase());
        
        // Check that we got the "Defeat!" message
        boolean hasDefeatMessage = result.getMessages().stream()
            .anyMatch(m -> m.contains("Defeat!")); // found in line 86 of FightService.java
        assertTrue(hasDefeatMessage, "Should contain defeat message");
        
        // Verify cleanup
        assertTrue(sessionRepo.findBySessionToken(testSession.getSessionToken()).isEmpty(), "Session should be deleted");
        assertTrue(enemyRepo.findByGameSession(testSession).isEmpty(), "Enemies should be deleted");
        assertTrue(itemRepo.findByGameSession(testSession).isEmpty(), "Items should be deleted");
        assertTrue(shopRepo.findByGameSession(testSession).isEmpty(), "Shop events should be deleted");
        assertTrue(battleRepo.findByGameSessionOrderByBattleTimeDesc(testSession).isEmpty(), "Battle events should be deleted");
    }
}
