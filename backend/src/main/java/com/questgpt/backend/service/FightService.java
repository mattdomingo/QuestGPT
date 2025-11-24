package com.questgpt.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
import com.questgpt.backend.util.Mappers;

/**
 * FightService.java
 * 
 * Service layer for handling fight/battle workflows
 * Manages enemy spawning, battle processing, and battle event recording
 * 
 * Fight Mechanics:
 * - Player has three actions: ATTACK, DODGE, REST
 * - Enemy ALWAYS attacks every turn
 * - Stamina management: Attack costs 10, Dodge costs 5, Rest recovers 20
 * - Player damage is base damage + weapon bonus
 * - Player HP is base HP + armor bonus
 * - Victory when enemy HP reaches 0
 * - Defeat when player HP reaches 0
 */
@Service
public class FightService {
    
    // Stamina costs
    private static final int ATTACK_STAMINA_COST = 10;
    private static final int DODGE_STAMINA_COST = 5;
    private static final int REST_STAMINA_GAIN = 20;
    
    // Enemy stat scaling constants
    private static final int ENEMY_BASE_HP = 50;
    private static final int ENEMY_HP_PER_LEVEL = 10;
    private static final int ENEMY_BASE_DAMAGE = 10;
    private static final int ENEMY_DAMAGE_PER_LEVEL = 2;
    private static final int ENEMY_BASE_COINS = 20;
    private static final int ENEMY_COINS_PER_LEVEL = 5;
    
    // Level progression constants
    private static final int ENEMIES_PER_LEVEL_UP = 3;
    
    // UI formatting constants
    private static final String BATTLE_STATUS_DIVIDER = "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━";
    
    private final GameSessionRepository sessionRepo;
    private final EnemyRepository enemyRepo;
    private final BattleEventRepository battleRepo;
    private final SessionManagementService sessionManagementService;
    
    public FightService(GameSessionRepository sessionRepo,
                       EnemyRepository enemyRepo,
                       BattleEventRepository battleRepo,
                       SessionManagementService sessionManagementService) {
        this.sessionRepo = sessionRepo;
        this.enemyRepo = enemyRepo;
        this.battleRepo = battleRepo;
        this.sessionManagementService = sessionManagementService;
    }
    
    /**
     * Handle a fight action command from the player
     * 
     * @param token Session token for authentication
     * @param command Fight command (ATTACK, DODGE, REST)
     * @return SessionView with updated game state
     * @throws IllegalArgumentException if session token is invalid
     */
    @Transactional
    public SessionView handleFightAction(String token, FightCommand command) {
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(token);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        
        session.setCurrentPhase(GameSession.GamePhase.FIGHT);
        
        Enemy currentEnemy = getOrSpawnEnemy(session);
        
        // Store original enemy HP before battle for accurate damage tracking
        int originalEnemyHp = currentEnemy.getHp();
        int originalPlayerHp = session.getCurrentHp();
        
        // Process battle turn
        List<String> turnMessages = processBattleTurn(session, currentEnemy, command, session.getDamage());
        
        // Build complete status messages
        List<String> messages = new ArrayList<>();
        messages.addAll(turnMessages);
        messages.addAll(buildFightStatusMessages(session, currentEnemy));
        
        // Check for victory/defeat
        if (currentEnemy.getHp() <= 0) {
            handleVictory(session, currentEnemy, messages, originalEnemyHp, originalPlayerHp);
        } else if (session.getCurrentHp() <= 0) {
            return handleDefeat(session, currentEnemy, messages);
        }
        
        return Mappers.toSessionView(session, messages, null, currentEnemy);
    }
    
    /**
     * Handle player victory after defeating an enemy
     * Records battle statistics, awards coins, and transitions to REWARD phase
     * 
     * @param session The game session
     * @param enemy The defeated enemy
     * @param messages List to add victory messages to
     * @param originalEnemyHp The enemy's HP at the start of battle
     * @param originalPlayerHp The player's HP at the start of battle
     */
    private void handleVictory(GameSession session, Enemy enemy, List<String> messages, 
                               int originalEnemyHp, int originalPlayerHp) {
        messages.add("Victory! You defeated " + enemy.getName() + "!");
        messages.add("You earned " + enemy.getCoins() + " coins!");
        
        // Calculate accurate damage statistics
        int totalDamageDealt = originalEnemyHp; // Player dealt enough damage to reduce enemy HP to 0
        int totalDamageTaken = originalPlayerHp - session.getCurrentHp();
        
        // Record the battle and update session
        recordBattle(session, enemy, totalDamageDealt, totalDamageTaken, true);
        session.setCurrentPhase(GameSession.GamePhase.REWARD);
    }
    
    /**
     * Handle player defeat after HP reaches zero
     * Cleans up session data and returns GAME_OVER view
     * 
     * @param session The game session
     * @param enemy The enemy that defeated the player
     * @param messages List to add defeat messages to
     * @return SessionView with GAME_OVER phase
     */
    private SessionView handleDefeat(GameSession session, Enemy enemy, List<String> messages) {
        messages.add("Defeat! You were defeated by " + enemy.getName() + "...");
        session.setCurrentPhase(GameSession.GamePhase.GAME_OVER);
        
        // Clean up session data on defeat - delegated to SessionManagementService
        sessionManagementService.cleanupSession(session);
        
        // Return final view with GAME_OVER phase
        return Mappers.toSessionView(session, messages, null, enemy);
    }
    
    /**
     * Process a single turn of battle
     * Player takes action, then enemy ALWAYS attacks
     * 
     * NOTE: This method could be refactored in the future to use a CombatState or BattleTurn
     * object to encapsulate turn state, which would reduce parameter passing and improve testability.
     * 
     * @param session The game session (modified in place)
     * @param enemy The current enemy (modified in place)
     * @param command The player's action
     * @param playerDamage Player's actual damage (including equipment)
     * @return List of messages describing what happened this turn
     */
    private List<String> processBattleTurn(GameSession session, Enemy enemy, 
                                           FightCommand command, int playerDamage) {
        List<String> messages = new ArrayList<>();
        
        boolean playerDodged = false;
        
        // Execute player action
        switch (command.getAction()) {
            case ATTACK:
                // Check stamina
                if (session.getCurrentStamina() < ATTACK_STAMINA_COST) {
                    performForcedRest(session, messages);
                } else {
                    // Player attacks
                    enemy.setHp(enemy.getHp() - playerDamage);
                    session.setCurrentStamina(session.getCurrentStamina() - ATTACK_STAMINA_COST);
                    
                    messages.add("You attack " + enemy.getName() + " for " + 
                               playerDamage + " damage!");
                    messages.add("Stamina: " + session.getCurrentStamina() + 
                               "/" + session.getMaxStamina());
                }
                break;
                
            case DODGE:
                // Check stamina
                if (session.getCurrentStamina() < DODGE_STAMINA_COST) {
                    performForcedRest(session, messages);
                } else {
                    // Player dodges
                    playerDodged = true;
                    session.setCurrentStamina(session.getCurrentStamina() - DODGE_STAMINA_COST);
                    messages.add("You prepare to dodge the next attack!");
                    messages.add("Stamina: " + session.getCurrentStamina() + 
                               "/" + session.getMaxStamina());
                }
                break;
                
            case REST:
                // Player rests
                int staminaRecovered = Math.min(
                    session.getCurrentStamina() + REST_STAMINA_GAIN, 
                    session.getMaxStamina()
                ) - session.getCurrentStamina();
                
                session.setCurrentStamina(
                    Math.min(session.getCurrentStamina() + REST_STAMINA_GAIN, 
                           session.getMaxStamina())
                );
                
                messages.add("You rest to recover stamina...");
                messages.add("Recovered " + staminaRecovered + " stamina (now: " + 
                           session.getCurrentStamina() + "/" + session.getMaxStamina() + ")");
                break;
        }
        
        // Enemy ALWAYS attacks (if still alive)
        if (enemy.getHp() > 0) {
            int enemyDamage = enemy.getDamage();
            
            if (playerDodged) {
                messages.add("You successfully dodged " + enemy.getName() + "'s attack!");
            } else {
                session.setCurrentHp(session.getCurrentHp() - enemyDamage);
                messages.add(enemy.getName() + " attacks you for " + 
                           enemyDamage + " damage!");
            }
        }
        
        // Ensure HP doesn't go below 0
        if (session.getCurrentHp() < 0) {
            session.setCurrentHp(0);
        }
        if (enemy.getHp() < 0) {
            enemy.setHp(0);
        }
        
        // Note: No explicit save needed - @Transactional handles persistence
        
        return messages;
    }
    
    /**
     * Enter combat phase without taking an action
     * Transitions to FIGHT phase and spawns an enemy if needed
     * 
     * @param token Session token for authentication
     * @return SessionView with battle introduction and available actions
     * @throws IllegalArgumentException if session token is invalid
     */
    @Transactional
    public SessionView enterFight(String token) {
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(token);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        
        session.setCurrentPhase(GameSession.GamePhase.FIGHT);
        
        Enemy currentEnemy = getOrSpawnEnemy(session);
        
        List<String> messages = new ArrayList<>();
        messages.add("A wild " + currentEnemy.getName() + " appears!");
        messages.addAll(buildFightStatusMessages(session, currentEnemy));
        messages.add("");
        messages.add("Choose your action:");
        messages.add("• 'attack' - Deal damage (costs " + ATTACK_STAMINA_COST + " stamina)");
        messages.add("• 'dodge' - Avoid enemy's attack (costs " + DODGE_STAMINA_COST + " stamina)");
        messages.add("• 'rest' - Recover " + REST_STAMINA_GAIN + " stamina");
        
        return Mappers.toSessionView(session, messages, null, currentEnemy);
    }
    
    /**
     * Spawn a new enemy for the player to fight
     * Enemy stats scale with player level to maintain challenge
     * 
     * @param session The game session to spawn enemy for
     * @return Newly created Enemy entity
     */
    @Transactional
    public Enemy spawnEnemy(GameSession session) {
        int playerLevel = session.getLevel();
        
        // Base stats scale with level using defined constants
        int enemyHp = ENEMY_BASE_HP + (playerLevel * ENEMY_HP_PER_LEVEL);
        int enemyDamage = ENEMY_BASE_DAMAGE + (playerLevel * ENEMY_DAMAGE_PER_LEVEL);
        int coinReward = ENEMY_BASE_COINS + (playerLevel * ENEMY_COINS_PER_LEVEL);
        
        // Enemy name based on level
        String enemyName = "Level " + playerLevel + " Monster";
        
        // Note: Stamina and Speed fields removed from Enemy entity as they were unused
        Enemy enemy = new Enemy(enemyName, enemyHp, enemyDamage, coinReward, session);
        
        return enemyRepo.save(enemy);
    }
    
    /**
     * Record a completed battle in the battle history
     * Updates session statistics including coins, enemies defeated, and level progression
     * 
     * @param session The game session (modified in place)
     * @param enemy The enemy fought
     * @param damageDealt Damage player dealt to enemy
     * @param damageTaken Damage player took from enemy
     * @param victory Whether player won
     * @return Recorded BattleEvent
     */
    @Transactional
    public BattleEvent recordBattle(GameSession session, Enemy enemy, 
                                   int damageDealt, int damageTaken, boolean victory) {
        // Calculate coins earned (only on victory)
        int coinsEarned = victory ? (enemy.getCoins() != null ? enemy.getCoins() : 0) : 0;
        
        // Update session stats on victory
        if (victory) {
            session.setEnemiesDefeated(session.getEnemiesDefeated() + 1);
            session.setCoins(session.getCoins() + coinsEarned);
            
            // Level up every N enemies (defined by ENEMIES_PER_LEVEL_UP constant)
            if (session.getEnemiesDefeated() % ENEMIES_PER_LEVEL_UP == 0) {
                session.setLevel(session.getLevel() + 1);
            }
        }
        
        BattleEvent battleEvent = new BattleEvent(
            session,
            enemy,
            damageDealt,
            damageTaken,
            victory,
            coinsEarned
        );
        
        return battleRepo.save(battleEvent);
    }
    
    /**
     * Get current enemy or spawn new one if none exists
     */
    private Enemy getOrSpawnEnemy(GameSession session) {
        return enemyRepo.findByGameSession(session).stream()
            .filter(e -> e.getHp() > 0)
            .findFirst()
            .orElseGet(() -> spawnEnemy(session));
    }
    
    /**
     * Perform forced rest when player has insufficient stamina for an action
     * Updates session stamina and adds appropriate messages
     * 
     * @param session The game session (modified in place)
     * @param messages List to add rest messages to
     */
    private void performForcedRest(GameSession session, List<String> messages) {
        messages.add("Not enough stamina to perform that action! You must rest.");
        messages.add("You are forced to rest due to exhaustion...");
        
        int newStamina = Math.min(
            session.getCurrentStamina() + REST_STAMINA_GAIN, 
            session.getMaxStamina()
        );
        session.setCurrentStamina(newStamina);
        
        messages.add("Recovered " + REST_STAMINA_GAIN + " stamina (now: " + 
                   newStamina + "/" + session.getMaxStamina() + ")");
    }
    
    /**
     * Build status messages showing current battle state
     * Displays player and enemy vitals in a formatted layout
     * 
     * @param session The game session
     * @param enemy The current enemy
     * @return List of formatted status messages
     */
    private List<String> buildFightStatusMessages(GameSession session, Enemy enemy) {
        List<String> status = new ArrayList<>();
        
        status.add(BATTLE_STATUS_DIVIDER);
        status.add("BATTLE STATUS");
        status.add(BATTLE_STATUS_DIVIDER);
        status.add("Your HP: " + Math.max(session.getCurrentHp(), 0) + "/" + session.getMaxHp());
        status.add("Your Stamina: " + session.getCurrentStamina() + "/" + session.getMaxStamina());
        status.add(BATTLE_STATUS_DIVIDER);
        status.add(enemy.getName() + " HP: " + Math.max(enemy.getHp(), 0));
        status.add(BATTLE_STATUS_DIVIDER);
        
        return status;
    }
}