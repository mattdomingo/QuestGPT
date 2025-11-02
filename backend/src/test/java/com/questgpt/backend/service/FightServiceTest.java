package com.questgpt.backend.service;

import com.questgpt.backend.entity.Enemy;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.repository.BattleEventRepository;
import com.questgpt.backend.repository.EnemyRepository;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class FightServiceTest {

    @Autowired
    private FightService fightService;

    @Autowired
    private GameSessionRepository sessionRepo;

    @Autowired
    private EnemyRepository enemyRepo;

    private GameSession testSession;

    @BeforeEach
    void setUp() {
        // Create a test game session
        testSession = new GameSession();
        testSession.setSessionToken("test-token-123");
        testSession.setPlayerName("Test Player");
        testSession.setBuildType(GameSession.BuildType.Balanced);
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
}
