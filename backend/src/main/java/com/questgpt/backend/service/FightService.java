package com.questgpt.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.FightCommand;
import com.questgpt.backend.dto.FightCommand.FightAction;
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
            // Battle continues - show status
            messages.addAll(buildFightStatusMessages(session, currentEnemy));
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
     * 1. Both player and enemy declare actions at the same time
     * 2. Actions resolve simultaneously based on STARTING positions:
     *    - Attacks check if target was at attacked position at START of turn
     *    - Dodges move to new position and evade incoming attacks
     *    - If you attack where enemy dodges TO, you hit them there
     *    - If you attack where enemy started and they dodge away, you miss
     * 3. Position changes apply AFTER damage resolution
     * 4. Enemy cannot dodge to their current position (must move to different position)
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
        Position startPlayerPos = session.getPlayerPosition();
        Position startEnemyPos = enemy.getEnemyPosition();
        
        // Enemy: Randomly choose action and direction
        EnemyAction enemyAction = Math.random() < 0.8 ? EnemyAction.ATTACK : EnemyAction.DODGE;
        Position enemyTargetPos;
        
        // Ensure enemy doesn't dodge to same position
        if (enemyAction == EnemyAction.DODGE) {
            // Get list of valid dodge positions (not current position)
            List<Position> validDodgePositions = new ArrayList<>();
            for (Position pos : Position.values()) {
                if (pos != startEnemyPos) {
                    validDodgePositions.add(pos);
                }
            }
            // Randomly select from valid positions
            enemyTargetPos = validDodgePositions.get((int)(Math.random() * validDodgePositions.size()));
        } else {
            // For attacks, enemy attacks where player was at end of previous turn (FOR NOW)
            enemyTargetPos = startPlayerPos;
        }
        
        // Calculate NEW positions (where each combatant will be after actions)
        Position newPlayerPos = startPlayerPos;  // Default: stay in place
        Position newEnemyPos = startEnemyPos;    // Default: stay in place
        
        boolean playerHitEnemy = false;
        boolean enemyHitPlayer = false;
        
         // Execute player action
        FightAction playerAction = command.getAction();
        Position playerTargetPos = command.getDirection();
        
        // Check player stamina and adjust action if needed
        if (playerAction == FightAction.ATTACK && session.getCurrentStamina() < ATTACK_STAMINA_COST) {
            playerAction = FightAction.REST;
            playerTargetPos = startPlayerPos;
        } else if (playerAction == FightAction.DODGE && session.getCurrentStamina() < DODGE_STAMINA_COST) {
            playerAction = FightAction.REST;
            playerTargetPos = startPlayerPos;
        }
        
        // Calculate where player will end up
        if (playerAction == FightAction.DODGE) {
            newPlayerPos = playerTargetPos;
        }
        
        // Calculate where enemy will end up
        if (enemyAction == EnemyAction.DODGE) {
            newEnemyPos = enemyTargetPos;
        }
        
        
        // PLAYER ATTACKS ENEMY
        if (playerAction == FightAction.ATTACK) {
            session.setCurrentStamina(session.getCurrentStamina() - ATTACK_STAMINA_COST);
            messages.add("═════ You strike " + playerTargetPos.name() + "! ═════");
            
            // Hit if: attack targets where enemy ENDS UP after their action
            if (playerTargetPos == newEnemyPos) {
                // Direct hit, You attacked where they are/will be
                enemy.setHp(enemy.getHp() - playerDamage);
                playerHitEnemy = true;
                messages.add("     Direct hit! - " + playerDamage + " damage dealt");
            } else {
                // Miss - they're not at that position after their action
                if (enemyAction == EnemyAction.DODGE && playerTargetPos == startEnemyPos) {
                    messages.add("     The " + enemy.getName() + " evades!");
                } else {
                    messages.add("     Missed!");
                }
            }
            messages.add("    -" + ATTACK_STAMINA_COST + " stamina");
        }
        
        // PLAYER DODGES
        else if (playerAction == FightAction.DODGE) {
            session.setCurrentStamina(session.getCurrentStamina() - DODGE_STAMINA_COST);
            messages.add("═════ You dodge to " + playerTargetPos.name() + "! ═════");
            messages.add("    -" + DODGE_STAMINA_COST + " stamina");
        }
        
        // PLAYER RESTS
        else if (playerAction == FightAction.REST) {
            int staminaRecovered = Math.min(
                session.getCurrentStamina() + REST_STAMINA_GAIN, 
                session.getMaxStamina()
            ) - session.getCurrentStamina();
            
            session.setCurrentStamina(
                Math.min(session.getCurrentStamina() + REST_STAMINA_GAIN, 
                       session.getMaxStamina())
            );
            
            if (session.getCurrentStamina() == 0) {
                messages.add("═════ No stamina! Forced to rest... ═════");
            } else {
                messages.add("═════ You have to catch your breath... ═════");
            }
            messages.add("    +" + staminaRecovered + " stamina recovered");
        }
        
        // Execute enemy action
        if (enemy.getHp() > 0) {
            int enemyDamage = enemy.getDamage();
            
            // ENEMY ATTACKS PLAYER
            if (enemyAction == EnemyAction.ATTACK) {
                
                //This line changes the odds so that the monster will attack the player's starting position 
                // 80% of the time and the player's current position 20% of the time (ensuring a hit)
                enemyTargetPos = Math.random() < 0.8 ? startPlayerPos : newPlayerPos;

                messages.add("═════ The " + enemy.getName() + " attacks " + enemyTargetPos.name() + "! ═════");

                // Hit if: attack targets where player ENDS UP after their action
                if (enemyTargetPos == newPlayerPos) {
                    // Hit! Enemy attacked where you are/will be
                    session.setCurrentHp(session.getCurrentHp() - enemyDamage);
                    enemyHitPlayer = true;
                    messages.add("     " + enemyDamage + " damage received!");
                } else {
                    // Missed
                    if (playerAction == FightAction.DODGE && enemyTargetPos == startPlayerPos) {
                        messages.add("     You evade!");
                    } else {
                        messages.add("     Missed!");
                    }
                }
            }
            
            // ENEMY DODGES
            else { // EnemyAction.DODGE
                messages.add("═════ The " + enemy.getName() + " dodges to " + enemyTargetPos.name() + "! ═════");
            }
        }
        
        // apply position changes
        session.setPlayerPosition(newPlayerPos);
        if (enemy.getHp() > 0) {
            enemy.setEnemyPosition(newEnemyPos);
        }
        
        // Show current positions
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
                // Recalculate max stats for new level and fully restore HP/Stamina
                session.updateStats();
                session.setCurrentHp(session.getMaxHp());
                session.setCurrentStamina(session.getMaxStamina());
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
        messages.add(" You're forced to rest from exhaustion...");
        
        int newStamina = Math.min(
            session.getCurrentStamina() + REST_STAMINA_GAIN, 
            session.getMaxStamina()
        );
        session.setCurrentStamina(newStamina);
        
        messages.add("     " + REST_STAMINA_GAIN + " stamina recovered");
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