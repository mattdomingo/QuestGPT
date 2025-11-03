/**
 * FightService.java
 * 
 * Service layer for handling combat/fight actions.
 * Manages battle flow, enemy spawning, damage calculations, and battle event recording.
 * 
 * Primary Purpose:
 * - Process fight actions from player input
 * - Load or spawn enemies for combat
 * - Simulate battle mechanics (to be expanded by combat engineer)
 * - Record battle events in database
 * - Update player and enemy stats
 * - Return updated game state as SessionView
 * 
 * Current Implementation:
 * - Stub/framework for future combat system
 * - Basic battle simulation placeholder
 * - Proper data flow structure for expansion
 */

package com.questgpt.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.FightCommand;
import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.entity.BattleEvent;
import com.questgpt.backend.entity.Enemy;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.repository.BattleEventRepository;
import com.questgpt.backend.repository.EnemyRepository;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;

/**
 * FightService.java
 * 
 * Service layer for handling fight/battle workflows
 * Manages enemy spawning, battle processing, and battle event recording
 */
@Service
public class FightService {
    
    private final GameSessionRepository sessionRepo;
    private final EnemyRepository enemyRepo;
    private final BattleEventRepository battleRepo;
    private final ItemRepository itemRepo;
    
    public FightService(GameSessionRepository sessionRepo,
                       EnemyRepository enemyRepo,
                       BattleEventRepository battleRepo,
                       ItemRepository itemRepo) {
        this.sessionRepo = sessionRepo;
        this.enemyRepo = enemyRepo;
        this.battleRepo = battleRepo;
        this.itemRepo = itemRepo;
    }
    
    /**
     * Handle a fight action from the player (simplified natural language version)
     * 
     * @param sessionToken Session token for authentication
     * @param command Natural language command from player
     * @return SessionView with updated game state
     */
    @Transactional
    public SessionView handleFightAction(String sessionToken, String command) {
        // For now, implement simple battle simulation
        // TODO: Combat engineer can expand this with detailed subroutines later
        return simulateSimpleBattle(sessionToken, command);
    }
    
    /**
     * Spawn a new enemy for the player to fight
     * 
     * @param session The game session to spawn enemy for
     * @return Newly created Enemy entity
     */
    @Transactional
    public Enemy spawnEnemy(GameSession session) {
        // 1. Generate enemy stats based on player level
        // Scale enemy difficulty with player progression
        int playerLevel = session.getLevel();
        
        // Base stats scale with level
        int enemyHp = 50 + (playerLevel * 10); // HP increases by 10 per level
        int enemyDamage = 10 + (playerLevel * 2); // Damage increases by 2 per level
        int enemySpeed = 8 + (playerLevel * 1); // Speed increases by 1 per level
        int enemyStamina = 100; // Fixed stamina for now
        int coinReward = 20 + (playerLevel * 5); // Coin reward scales with level
        
        // Simple enemy name based on level
        String enemyName = "Level " + playerLevel + " Monster";
        
        // 2. Create Enemy entity linked to session
        // This enemy belongs to this specific game session
        Enemy enemy = new Enemy(enemyName, enemyHp, enemyStamina, enemyDamage, enemySpeed, coinReward, session);
        
        // 3. Save and return enemy
        // Persist to database so it can be referenced later
        return enemyRepo.save(enemy);
    }
    
    /**
     * Process a single turn of battle between player and enemy
     * 
     * @param session The game session
     * @param enemy The current enemy
     * @param command The player's action
     */
    @Transactional
    public void processBattle(GameSession session, Enemy enemy, FightCommand command) {
        // 1. Execute player action (attack, dodge, rest, etc.)
        switch (command.getAction()) {
            case ATTACK:
                // Player attacks enemy
                // Check if player has enough stamina (attacks cost 10 stamina)
                if (session.getCurrentStamina() >= 10) {
                    // Deal damage to enemy based on player's damage stat
                    int damageDealt = session.getDamage();
                    enemy.setHp(enemy.getHp() - damageDealt);
                    
                    // Consume stamina for attack
                    session.setCurrentStamina(session.getCurrentStamina() - 10);
                } else {
                    // Not enough stamina - attack fails
                    // Player still loses turn but no damage is dealt
                }
                break;
                
            case DODGE:
                // Player attempts to dodge next attack
                // Dodging costs stamina but reduces damage taken
                if (session.getCurrentStamina() >= 5) {
                    session.setCurrentStamina(session.getCurrentStamina() - 5);
                    // Reduce incoming damage by 50% (handled in enemy turn)
                }
                break;
                
            case REST:
                // Player rests to recover stamina and small HP
                // Recover 20 stamina (don't exceed max)
                int newStamina = Math.min(session.getCurrentStamina() + 20, session.getMaxStamina());
                session.setCurrentStamina(newStamina);
                
                // Recover 5 HP (don't exceed max)
                int newHp = Math.min(session.getCurrentHp() + 5, session.getMaxHp());
                session.setCurrentHp(newHp);
                break;
                
            case SWITCH_WEAPON:
                // Player switches to different weapon
                // TODO: Implement weapon switching once equipment system is ready
                // For now, this is a placeholder action
                break;
        }
        
        // 2. Enemy takes turn (if still alive)
        if (enemy.getHp() > 0) {
            // Check if enemy has stamina to attack
            if (enemy.getStamina() >= 10) {
                // Enemy attacks player
                int enemyDamage = enemy.getDamage();
                
                // Reduce damage if player dodged
                if (command.getAction() == FightCommand.FightAction.DODGE) {
                    enemyDamage = enemyDamage / 2; // 50% damage reduction
                }
                
                // Apply damage to player
                session.setCurrentHp(session.getCurrentHp() - enemyDamage);
                
                // Enemy consumes stamina
                enemy.setStamina(enemy.getStamina() - 10);
            } else {
                // Enemy rests to recover stamina
                enemy.setStamina(Math.min(enemy.getStamina() + 15, 100));
            }
        }
        
        // 3. Update HP/stamina for both
        // Ensure HP doesn't go below 0
        if (session.getCurrentHp() < 0) {
            session.setCurrentHp(0);
        }
        if (enemy.getHp() < 0) {
            enemy.setHp(0);
        }
        
        // Save updated states
        enemyRepo.save(enemy);
        sessionRepo.save(session);
    }
    
    /**
     * Record a completed battle in the battle history
     * 
     * @param session The game session
     * @param enemy The enemy fought
     * @param damageDealt Damage player dealt to enemy
     * @param damageTaken Damage player took from enemy
     * @param victory Whether player won
     * @return Recorded BattleEvent
     */
    @Transactional
    public BattleEvent recordBattle(GameSession session, Enemy enemy, 
                                   int damageDealt, int damageTaken, boolean victory) {
        // 1. Create BattleEvent with all stats
        // This records the battle for history/statistics
        
        // 2. Calculate coins earned
        // Player gets coins only if they won
        int coinsEarned = victory ? enemy.getCoins() : 0;
        
        // 3. Update session stats (enemies_defeated, coins)
        if (victory) {
            // Increment enemies defeated counter
            session.setEnemiesDefeated(session.getEnemiesDefeated() + 1);
            
            // Award coins to player
            session.setCoins(session.getCoins() + coinsEarned);
            
            // Check if player should level up (every 3 enemies)
            if (session.getEnemiesDefeated() % 3 == 0) {
                session.setLevel(session.getLevel() + 1);
            }
        }
        
        // Create battle event record
        BattleEvent battleEvent = new BattleEvent(
            session,
            enemy,
            damageDealt,
            damageTaken,
            victory,
            coinsEarned
        );
        
        // 4. Save and return BattleEvent
        throw new UnsupportedOperationException("Battle recording not yet implemented");
    }
    
    // ==================== SIMPLE BATTLE SIMULATION (TEMPORARY) ====================
    // These methods provide a basic battle flow until the combat engineer implements
    // the full system with detailed subroutines (attack/defend/flee/items)
    
    /**
     * Simple battle simulation for natural language input
     */
    private SessionView simulateSimpleBattle(String sessionToken, String command) {
        GameSession session = sessionRepo.findBySessionToken(sessionToken)
            .orElseThrow(() -> new IllegalArgumentException("Invalid session token"));
        
        Enemy enemy = getOrSpawnEnemy(session);
        BattleResult result = executeBattleTurn(session, enemy);
        
        // Apply results
        session.setCurrentHp(result.playerHpAfter);
        if (result.victory) {
            session.setCoins(session.getCoins() + result.coinsEarned);
            Integer currentDefeated = session.getEnemiesDefeated();
            session.setEnemiesDefeated((currentDefeated != null ? currentDefeated : 0) + 1);
            session.setCurrentPhase(GameSession.GamePhase.REWARD);
        } else if (result.playerHpAfter <= 0) {
            session.setCurrentPhase(GameSession.GamePhase.GAME_OVER);
        } else {
            session.setCurrentPhase(GameSession.GamePhase.FIGHT);
        }
        
        enemy.setHp(result.enemyHpAfter);
        enemyRepo.save(enemy);
        sessionRepo.save(session);
        
        BattleEvent battleEvent = new BattleEvent(
            session, enemy, result.damageDealt, result.damageTaken, 
            result.victory, result.coinsEarned
        );
        battleRepo.save(battleEvent);
        
        java.util.List<com.questgpt.backend.entity.Item> inventory = itemRepo.findByGameSession(session);
        java.util.List<String> messages = java.util.List.of(result.narrativeMessage);
        
        return com.questgpt.backend.util.Mappers.toSessionView(
            session, messages, inventory, java.util.Collections.emptyList(), enemy
        );
    }
    
    private Enemy getOrSpawnEnemy(GameSession session) {
        java.util.List<Enemy> enemies = enemyRepo.findByGameSession(session);
        return enemies.stream()
            .filter(e -> e.getHp() > 0)
            .findFirst()
            .orElseGet(() -> spawnNewEnemy(session));
    }
    
    private Enemy spawnNewEnemy(GameSession session) {
        Enemy enemy = new Enemy();
        enemy.setName("Goblin Scout");
        enemy.setHp(50);
        enemy.setStamina(50);
        enemy.setDamage(10);
        enemy.setSpeed(8);
        enemy.setCoins(20);
        enemy.setGameSession(session);
        return enemyRepo.save(enemy);
    }
    
    private BattleResult executeBattleTurn(GameSession session, Enemy enemy) {
        BattleResult result = new BattleResult();
        
        int playerDamage = session.getDamage();
        int enemyDamage = enemy.getDamage();
        int enemyHpAfter = Math.max(0, enemy.getHp() - playerDamage);
        int playerHpAfter = session.getCurrentHp();
        
        if (enemyHpAfter > 0) {
            playerHpAfter = Math.max(0, playerHpAfter - enemyDamage);
            result.narrativeMessage = String.format(
                "You strike %s for %d damage! %s retaliates for %d damage!",
                enemy.getName(), playerDamage, enemy.getName(), enemyDamage
            );
        } else {
            result.narrativeMessage = String.format(
                "You strike %s for %d damage and defeat them! You earned %d coins.",
                enemy.getName(), playerDamage, enemy.getCoins()
            );
        }
        
        result.playerHpAfter = playerHpAfter;
        result.enemyHpAfter = enemyHpAfter;
        result.damageDealt = playerDamage;
        result.damageTaken = enemyDamage;
        result.victory = enemyHpAfter <= 0;
        result.coinsEarned = result.victory ? enemy.getCoins() : 0;
        
        return result;
    }
    
    private static class BattleResult {
        int playerHpAfter;
        int enemyHpAfter;
        int damageDealt;
        int damageTaken;
        boolean victory;
        int coinsEarned;
        String narrativeMessage;
    }
}

