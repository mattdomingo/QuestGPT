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
import com.questgpt.backend.entity.Position;
import com.questgpt.backend.repository.BattleEventRepository;
import com.questgpt.backend.repository.EnemyRepository;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.util.Mappers;

/**
 * FightService.java
 * 
 * Service layer for handling fight/battle workflows with directional combat
 * Manages enemy spawning, battle processing, and battle event recording
 * 
 * Enhanced Fight Mechanics:
 * - Player has three actions: ATTACK, DODGE, REST
 * - Each ATTACK and DODGE action includes a direction (LEFT, CENTER, RIGHT)
 * - Enemy randomly selects action (ATTACK or DODGE) and direction each turn
 * - Stamina management: Attack costs 10, Dodge costs 5, Rest recovers 20
 * - Forced REST when stamina reaches 0
 * 
 * Directional Combat Rules:
 * - Attack hits if: Player attacks position where enemy is located
 * - Dodge succeeds if: Player dodges to different position than enemy's attack
 * - Only DODGE changes combatant positions (Attack and Rest maintain position)
 * - Both player and enemy start at CENTER position
 * 
 * Win Conditions:
 * - Victory: Enemy HP reaches 0
 * - Defeat: Player HP reaches 0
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
    
    // Enemy action enum
    private enum EnemyAction {
        ATTACK,
        DODGE
    }
    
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
     * Handle a fight action command from the player with directional combat
     * 
     * @param token Session token for authentication
     * @param command Fight command (ATTACK, DODGE, REST with optional direction)
     * @return SessionView with updated game state
     * @throws IllegalArgumentException if session token is invalid or command is unrecognized
     */
    @Transactional
    public SessionView handleFightAction(String token, FightCommand command) {
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(token);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        
        // Handle unrecognized commands
        if (command.getAction() == FightCommand.FightAction.UNKNOWN) {
            throw new IllegalArgumentException(
                "Unrecognized command. Valid actions: 'attack [direction]', 'dodge [direction]', or 'rest'");
        }
        
        // Validate direction for ATTACK and DODGE
        if ((command.getAction() == FightCommand.FightAction.ATTACK || 
             command.getAction() == FightCommand.FightAction.DODGE) && 
            command.getDirection() == null) {
            throw new IllegalArgumentException(
                "Direction required for " + command.getAction().name().toLowerCase() + 
                ". Use: left, center, or right");
        }
        
        session.setCurrentPhase(GameSession.GamePhase.FIGHT);
        
        Enemy currentEnemy = getOrSpawnEnemy(session);
        
        // Store original enemy HP before battle for accurate damage tracking
        int originalEnemyHp = currentEnemy.getHp();
        int originalPlayerHp = session.getCurrentHp();
        
        // Process battle turn with directional combat
        List<String> turnMessages = processBattleTurnWithPositions(
            session, currentEnemy, command, session.getDamage()
        );
        
        // Build complete status messages
        List<String> messages = new ArrayList<>();
        messages.addAll(turnMessages);
        
        // Check for victory/defeat
        if (currentEnemy.getHp() <= 0) {
            handleVictory(session, currentEnemy, messages, originalEnemyHp, originalPlayerHp);
        } else if (session.getCurrentHp() <= 0) {
            return handleDefeat(session, currentEnemy, messages);
        } else {
            // Battle continues - show status and action menu
            messages.addAll(buildFightStatusMessages(session, currentEnemy));
            messages.addAll(buildActionMenu());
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
        // Calculate accurate damage statistics
        int totalDamageDealt = originalEnemyHp; // Player dealt enough damage to reduce enemy HP to 0
        int totalDamageTaken = originalPlayerHp - session.getCurrentHp();
        
        // Get coins earned from the enemy before recording battle
        int coinsEarned = enemy.getCoins() != null ? enemy.getCoins() : 0;
        
        // Record the battle and update session (this updates coins, enemies defeated, level)
        recordBattle(session, enemy, totalDamageDealt, totalDamageTaken, true);
        session.setCurrentPhase(GameSession.GamePhase.REWARD);
        
        // Reset positions after battle
        session.setPlayerPosition(Position.CENTER);
        
        // Add victory messages
        messages.add("═════ VICTORY ═════");
        messages.add("You have defeated the " + enemy.getName() + "!");
        messages.add("Coins earned: " + coinsEarned);
        messages.add("Enemies defeated: " + session.getEnemiesDefeated());
        messages.add("Current level: " + session.getLevel());
        messages.add("Type 'fight' to face another foe or 'shop' to visit the merchant.");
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
        messages.add("DEFEATED");
        messages.add("You have fallen to the " + enemy.getName() + "...");
        messages.add("Your quest ends here.");
        session.setCurrentPhase(GameSession.GamePhase.GAME_OVER);
        
        // Reset positions
        session.setPlayerPosition(Position.CENTER);
        
        // Clean up session data on defeat - delegated to SessionManagementService
        sessionManagementService.cleanupSession(session);
        
        // Return final view with GAME_OVER phase
        return Mappers.toSessionView(session, messages, null, enemy);
    }
    
    /**
     * Process a single turn of directional combat
     * 
     * Rules:
     * 1. Player executes action (Attack/Dodge/Rest) with direction
     * 2. Enemy randomly chooses action (Attack/Dodge) and direction
     * 3. Resolve outcomes based on positions:
     *    - Attack hits if target is at attacked position
     *    - Dodge moves to new position and evades attacks to other positions
     *    - Rest doesn't change position
     * 4. Only Dodge changes positions; Attack and Rest maintain current position
     * 
     * @param session The game session (modified in place)
     * @param enemy The current enemy (modified in place)
     * @param command The player's action
     * @param playerDamage Player's actual damage (including equipment)
     * @return List of messages describing what happened this turn
     */
    private List<String> processBattleTurnWithPositions(GameSession session, Enemy enemy, 
                                                         FightCommand command, int playerDamage) {
        List<String> messages = new ArrayList<>();
        
        // Get current positions
        Position playerPos = session.getPlayerPosition();
        Position enemyPos = enemy.getEnemyPosition();
        
        // Enemy: Randomly choose action and direction
        EnemyAction enemyAction = Math.random() < 0.5 ? EnemyAction.ATTACK : EnemyAction.DODGE;
        Position enemyTargetPos = Position.random();
        
        boolean playerHitEnemy = false;
        boolean enemyHitPlayer = false;
        
        // Execute player action
        switch (command.getAction()) {
            case ATTACK:
                // Check stamina
                if (session.getCurrentStamina() < ATTACK_STAMINA_COST) {
                    performForcedRest(session, messages);
                } else {
                    session.setCurrentStamina(session.getCurrentStamina() - ATTACK_STAMINA_COST);
                    Position attackDir = command.getDirection();
                    
                    messages.add("═════ You strike " + attackDir.name() + "! ═════");
                    
                    // Check if attack hits (player attacks where enemy is)
                    if (attackDir == enemyPos && enemyAction == EnemyAction.DODGE && enemyTargetPos != enemyPos) {
                        // Enemy successfully dodges away from this position to a different position
                        messages.add("     The " + enemy.getName() + " evades!");
                    } else if (attackDir == enemyPos) {
                        // Hit! Enemy is at that position and either:
                        // - Not dodging, OR
                        // - Dodging to the same position (not actually moving)
                        enemy.setHp(enemy.getHp() - playerDamage);
                        playerHitEnemy = true;
                        messages.add("     Direct hit! → " + playerDamage + " damage dealt");
                    } else {
                        // Missed - enemy not at that position
                        messages.add("     Missed! Enemy was at " + enemyPos.name());
                    }
                    messages.add("    -" + ATTACK_STAMINA_COST + " stamina");
                    // Player stays in current position
                }
                break;
                
            case DODGE:
                // Check stamina
                if (session.getCurrentStamina() < DODGE_STAMINA_COST) {
                    performForcedRest(session, messages);
                } else {
                    session.setCurrentStamina(session.getCurrentStamina() - DODGE_STAMINA_COST);
                    Position dodgeDir = command.getDirection();
                    
                    // Player moves to new position
                    session.setPlayerPosition(dodgeDir);
                    playerPos = dodgeDir;
                    
                    messages.add("═════ You dodge to " + dodgeDir.name() + "! ═════");
                    messages.add("    -" + DODGE_STAMINA_COST + " stamina");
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
                
                messages.add("═════ You catch your breath... ═════");
                messages.add("    +" + staminaRecovered + " stamina recovered");
                // Player stays in current position
                break;
                
            default:
                // UNKNOWN or any other action should have been caught earlier
                throw new IllegalStateException("Invalid action reached battle turn: " + command.getAction());
        }
        
        // Execute enemy action
        if (enemy.getHp() > 0) {
            int enemyDamage = enemy.getDamage();
            
            if (enemyAction == EnemyAction.ATTACK) {
                messages.add("═════ The " + enemy.getName() + " attacks " + enemyTargetPos.name() + "! ═════");
                
                // Check if enemy's attack hits player
                if (enemyTargetPos == playerPos) {
                    // Hit! Player is at that position
                    session.setCurrentHp(session.getCurrentHp() - enemyDamage);
                    enemyHitPlayer = true;
                    messages.add("     " + enemyDamage + " damage received!");
                } else {
                    // Missed
                    messages.add("     You were at " + playerPos.name() + " - No damage!");
                }
                // Enemy stays in current position
                
            } else { // EnemyAction.DODGE
                // Enemy dodges to new position
                enemy.setEnemyPosition(enemyTargetPos);
                enemyPos = enemyTargetPos;
                
                messages.add("═════ The " + enemy.getName() + " dodges to " + enemyTargetPos.name() + "! ═════");
            }
        }
        
        // Show current positions
        messages.add("");
        messages.add("Positions - You: " + session.getPlayerPosition().name() + " | " + 
                    enemy.getName() + ": " + enemy.getEnemyPosition().name());
        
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
        
        // Reset positions to CENTER at start of new fight
        session.setPlayerPosition(Position.CENTER);
        currentEnemy.setEnemyPosition(Position.CENTER);
        
        List<String> messages = new ArrayList<>();
        messages.add("═════ A " + currentEnemy.getName() + " blocks your path! ═════");
        messages.add("Both combatants take CENTER position!");
        messages.add("");
        messages.addAll(buildFightStatusMessages(session, currentEnemy));
        messages.addAll(buildActionMenu());
        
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
        enemy.setEnemyPosition(Position.CENTER); // Start at center
        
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
        messages.add("═════ Not enough stamina! ═════");
        messages.add("→ You're forced to rest from exhaustion...");
        
        int newStamina = Math.min(
            session.getCurrentStamina() + REST_STAMINA_GAIN, 
            session.getMaxStamina()
        );
        session.setCurrentStamina(newStamina);
        
        messages.add("    → " + REST_STAMINA_GAIN + " stamina recovered");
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
        int enemyHp = Math.max(enemy.getHp(), 0);
        int enemyMaxHp = ENEMY_BASE_HP + (session.getLevel() * ENEMY_HP_PER_LEVEL);
        String healthBar = buildHealthBar(enemyHp, enemyMaxHp, 20);
        
        status.add(enemy.getName().toUpperCase() + ": " + enemyHp + " HP " + healthBar);
        status.add("Position - You: " + session.getPlayerPosition().name() + " | " + 
                  enemy.getName() + ": " + enemy.getEnemyPosition().name());
        return status;
    }
    
    /**
     * Build a text-based health bar
     * 
     * @param currentHp Current HP value
     * @param maxHp Maximum HP value
     * @param barLength Length of the bar in characters
     * @return Formatted health bar string
     */
    private String buildHealthBar(int currentHp, int maxHp, int barLength) {
        double ratio = (double) currentHp / maxHp;
        int filledLength = (int) Math.round(ratio * barLength);
        
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < barLength; i++) {
            if (i < filledLength) {
                bar.append("█");
            } else {
                bar.append("░");
            }
        }
        bar.append("]");
        
        return bar.toString();
    }
    
    /**
     * Build action menu for combat
     * 
     * @return List of formatted action menu messages
     */
    private List<String> buildActionMenu() {
        List<String> menu = new ArrayList<>();
        
        menu.add("═════ ACTIONS ═════");
        menu.add("  attack [left|center|right]  │  Strike a position  (-" + ATTACK_STAMINA_COST + " stamina)");
        menu.add("  dodge [left|center|right]   │  Move & evade       (-" + DODGE_STAMINA_COST + " stamina)");
        menu.add("  rest                         │  Recover stamina    (+" + REST_STAMINA_GAIN + " stamina)");
        menu.add("");
        menu.add("Examples: 'attack left', 'dodge center', 'rest'");
        
        return menu;
    }
}