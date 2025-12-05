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
 * Service layer for handling fight/battle workflows
 * Manages enemy spawning, battle processing, and battle event recording
 * 
 * Combat Mechanics:
 * - Player has three actions: ATTACK, DODGE (left/right), REST
 * - ATTACK: Always hits, costs 10 stamina, deals player damage
 * - DODGE: Costs 10 stamina, success chance based on build type
 *   - Success: Avoid enemy damage + heal 15 HP
 *   - Fail: Take 50% enemy damage, no heal
 *   - Direction (left/right) is flavor only
 * - REST: Free stamina recovery (30), but enemy gets free attack if able
 * 
 * Dodge Success Rates by Build:
 * - Heavy: 30%
 * - Balanced: 50%
 * - Light: 70%
 * 
 * Enemy Behavior:
 * - Stamina scales with level: 50 + (10 * level)
 * - Attack costs 8 stamina
 * - Rest recovers 20 stamina
 * - AI: Attack when stamina >= 8, 50% chance to rest when below 20
 * - Cannot attack during player REST if out of stamina
 * 
 * Win Conditions:
 * - Victory: Enemy HP reaches 0
 * - Defeat: Player HP reaches 0
 */
@Service
public class FightService {
    
    // Player stamina costs
    private static final int ATTACK_STAMINA_COST = 10;
    private static final int DODGE_STAMINA_COST = 10;
    // Dynamic recovery baselines (final gain is scaled per level via max stats)
    private static final int MIN_REST_STAMINA_GAIN = 30;
    private static final double REST_STAMINA_PERCENT = 0.25; // 25% of max stamina
    
    // Dodge mechanics
    private static final int MIN_DODGE_HEAL_AMOUNT = 15;     // minimum heal on success
    private static final double DODGE_HEAL_PERCENT = 0.10;   // 10% of max HP
    private static final double DODGE_FAIL_DAMAGE_REDUCTION = 0.5;
    
    // Dodge success rates by build
    private static final double DODGE_CHANCE_HEAVY = 0.30;
    private static final double DODGE_CHANCE_BALANCED = 0.50;
    private static final double DODGE_CHANCE_LIGHT = 0.70;
    
    // Enemy stamina costs
    private static final int ENEMY_ATTACK_STAMINA_COST = 8;
    private static final int ENEMY_REST_STAMINA_GAIN = 20;
    private static final int ENEMY_LOW_STAMINA_THRESHOLD = 20;
    
    // Enemy stat scaling constants
    private static final int ENEMY_BASE_HP = 70;          // was 50
    private static final int ENEMY_HP_PER_LEVEL = 15;     // was 10
    private static final int ENEMY_BASE_DAMAGE = 14;      // was 10
    private static final int ENEMY_DAMAGE_PER_LEVEL = 3;  // was 2
    private static final int ENEMY_BASE_COINS = 20;
    private static final int ENEMY_COINS_PER_LEVEL = 5;
    private static final int ENEMY_BASE_STAMINA = 70;       // was 50
    private static final int ENEMY_STAMINA_PER_LEVEL = 12;  // was 10
    
    // Level progression constants
    private static final int ENEMIES_PER_LEVEL_UP = 3;
    
    // Enemy action enum
    private enum EnemyAction {
        ATTACK,
        REST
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
                "Unrecognized command. Valid actions: 'attack', 'dodge left/right', or 'rest'");
        }
        
        // Validate direction for DODGE only (direction is flavor)
        if (command.getAction() == FightCommand.FightAction.DODGE && 
            command.getDirection() == null) {
            throw new IllegalArgumentException(
                "Direction required for dodge. Use: 'dodge left' or 'dodge right'");
        }
        
        session.setCurrentPhase(GameSession.GamePhase.FIGHT);
        
        Enemy currentEnemy = getOrSpawnEnemy(session);
        
        // Store original enemy HP before battle for accurate damage tracking
        int originalEnemyHp = currentEnemy.getHp();
        int originalPlayerHp = session.getCurrentHp();
        
        // Process battle turn with simplified combat mechanics
        List<String> turnMessages = processBattleTurn(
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
        
        // Clean up session data on defeat - delegated to SessionManagementService
        sessionManagementService.cleanupSession(session);
        
        // Return final view with GAME_OVER phase
        return Mappers.toSessionView(session, messages, null, enemy);
    }
    
    /**
     * Process a single turn of combat
     * 
     * Rules:
     * 1. Player action resolves first
     * 2. If enemy is still alive, enemy responds
     * 3. ATTACK always hits, costs stamina
     * 4. DODGE has build-based success chance, heals on success, 50% damage on fail
     * 5. REST gives free stamina but enemy attacks if able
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
        
        // Get player action
        FightAction playerAction = command.getAction();
        Position dodgeDirection = command.getDirection();
        
        // Check player stamina and adjust action if needed
        if (playerAction == FightAction.ATTACK && session.getCurrentStamina() < ATTACK_STAMINA_COST) {
            messages.add("═════ Not enough stamina to attack! Forced to rest... ═════");
            playerAction = FightAction.REST;
        } else if (playerAction == FightAction.DODGE && session.getCurrentStamina() < DODGE_STAMINA_COST) {
            messages.add("═════ Not enough stamina to dodge! Forced to rest... ═════");
            playerAction = FightAction.REST;
        }
        
        // Determine enemy action based on stamina
        EnemyAction enemyAction = determineEnemyAction(enemy);
        int enemyDamage = enemy.getDamage();
        
        // === PLAYER ACTION PHASE ===
        if (playerAction == FightAction.ATTACK) {
            // Attack always hits
            session.setCurrentStamina(session.getCurrentStamina() - ATTACK_STAMINA_COST);
            enemy.setHp(enemy.getHp() - playerDamage);
            messages.add("═════ You attack! ═════");
            messages.add("     Direct hit! → " + playerDamage + " damage dealt");
            //messages.add("     -" + ATTACK_STAMINA_COST + " stamina");
        }
        else if (playerAction == FightAction.DODGE) {
            // Dodge costs stamina and has build-based success chance
            session.setCurrentStamina(session.getCurrentStamina() - DODGE_STAMINA_COST);
            double dodgeChance = getDodgeChance(session.getBuildType());
            boolean dodgeSuccess = Math.random() < dodgeChance;
            
            String directionText = dodgeDirection != null ? dodgeDirection.name().toLowerCase() : "aside";
            messages.add("═════ You dodge to the " + directionText + "! ═════");
            messages.add("     -" + DODGE_STAMINA_COST + " stamina");
            
            if (dodgeSuccess) {
                // Successful dodge: heal HP scaled by level (percent of max HP, min floor), avoid enemy damage
                int scaledHeal = (int) Math.ceil(session.getMaxHp() * DODGE_HEAL_PERCENT);
                int healAmount = Math.min(
                    Math.max(MIN_DODGE_HEAL_AMOUNT, scaledHeal),
                    session.getMaxHp() - session.getCurrentHp()
                );
                session.setCurrentHp(session.getCurrentHp() + healAmount);
                messages.add("     Success! You recover " + healAmount + " HP");
                
                // Enemy still acts but their attack will miss
                if (enemy.getHp() > 0) {
                    executeEnemyAction(enemy, enemyAction, messages, false, 0);
                }
            } else {
                // Failed dodge: take reduced damage, no heal
                messages.add("     Failed dodge!");
                
                // Enemy attacks with reduced damage if able
                if (enemy.getHp() > 0) {
                    int reducedDamage = (int)(enemyDamage * DODGE_FAIL_DAMAGE_REDUCTION);
                    executeEnemyAction(enemy, enemyAction, messages, true, reducedDamage);
                    if (enemyAction == EnemyAction.ATTACK && enemy.getCurrentStamina() >= ENEMY_ATTACK_STAMINA_COST) {
                        session.setCurrentHp(session.getCurrentHp() - reducedDamage);
                    }
                }
            }
        }
        else if (playerAction == FightAction.REST) {
            // Rest recovers stamina scaled by level (percent of max stamina, min floor); enemy gets free attack
            int scaledRestGain = (int) Math.ceil(session.getMaxStamina() * REST_STAMINA_PERCENT);
            int restGain = Math.max(MIN_REST_STAMINA_GAIN, scaledRestGain);
            int staminaRecovered = Math.min(restGain, session.getMaxStamina() - session.getCurrentStamina());
            session.setCurrentStamina(session.getCurrentStamina() + staminaRecovered);
            
            messages.add("═════ You rest to catch your breath... ═════");
            messages.add("     +" + staminaRecovered + " stamina recovered");
            
            // Enemy gets free attack (if they have stamina)
            if (enemy.getHp() > 0) {
                if (enemy.getCurrentStamina() >= ENEMY_ATTACK_STAMINA_COST) {
                    // Force enemy to attack during player rest
                    executeEnemyAction(enemy, EnemyAction.ATTACK, messages, true, enemyDamage);
                    session.setCurrentHp(session.getCurrentHp() - enemyDamage);
                } else {
                    // Enemy also has to rest
                    executeEnemyAction(enemy, EnemyAction.REST, messages, false, 0);
                }
            }
        }
        
        // === ENEMY ACTION PHASE (for ATTACK action only - dodge/rest handled above) ===
        if (playerAction == FightAction.ATTACK && enemy.getHp() > 0) {
            executeEnemyAction(enemy, enemyAction, messages, enemyAction == EnemyAction.ATTACK, enemyDamage);
            if (enemyAction == EnemyAction.ATTACK && enemy.getCurrentStamina() >= ENEMY_ATTACK_STAMINA_COST) {
                session.setCurrentHp(session.getCurrentHp() - enemyDamage);
            }
        }
        
        // Ensure HP doesn't go below 0
        if (session.getCurrentHp() < 0) {
            session.setCurrentHp(0);
        }
        if (enemy.getHp() < 0) {
            enemy.setHp(0);
        }
        
        return messages;
    }
    
    /**
     * Determine what action the enemy should take based on stamina
     */
    private EnemyAction determineEnemyAction(Enemy enemy) {
        int currentStamina = enemy.getCurrentStamina() != null ? enemy.getCurrentStamina() : 0;
        
        // Cannot attack if not enough stamina
        if (currentStamina < ENEMY_ATTACK_STAMINA_COST) {
            return EnemyAction.REST;
        }
        
        // If stamina is low, 50% chance to rest proactively
        if (currentStamina < ENEMY_LOW_STAMINA_THRESHOLD && Math.random() < 0.5) {
            return EnemyAction.REST;
        }
        
        // Otherwise, attack
        return EnemyAction.ATTACK;
    }
    
    /**
     * Execute enemy action and add appropriate messages
     */
    private void executeEnemyAction(Enemy enemy, EnemyAction action, List<String> messages, 
                                    boolean dealsFullDamage, int damageAmount) {
        if (action == EnemyAction.ATTACK) {
            if (enemy.getCurrentStamina() >= ENEMY_ATTACK_STAMINA_COST) {
                enemy.setCurrentStamina(enemy.getCurrentStamina() - ENEMY_ATTACK_STAMINA_COST);
                messages.add("═════ The " + enemy.getName() + " attacks! ═════");
                if (dealsFullDamage) {
                    messages.add("     " + damageAmount + " damage received!");
                } else {
                    messages.add("     The attack misses!");
                }
                //messages.add("     Enemy stamina: -" + ENEMY_ATTACK_STAMINA_COST);
            } else {
                // Forced to rest instead
                int staminaRecovered = Math.min(
                    ENEMY_REST_STAMINA_GAIN,
                    enemy.getMaxStamina() - enemy.getCurrentStamina()
                );
                enemy.setCurrentStamina(enemy.getCurrentStamina() + staminaRecovered);
                messages.add("═════ The " + enemy.getName() + " is exhausted and catches its breath... ═════");
                messages.add("     Enemy stamina: +" + staminaRecovered);
            }
        } else { // REST
            int staminaRecovered = Math.min(
                ENEMY_REST_STAMINA_GAIN,
                enemy.getMaxStamina() - enemy.getCurrentStamina()
            );
            enemy.setCurrentStamina(enemy.getCurrentStamina() + staminaRecovered);
            messages.add("═════ The " + enemy.getName() + " catches its breath... ═════");
            messages.add("     Enemy stamina: +" + staminaRecovered);
        }
    }
    
    /**
     * Get dodge success chance based on build type
     */
    private double getDodgeChance(GameSession.BuildType buildType) {
        return switch (buildType) {
            case HEAVY -> DODGE_CHANCE_HEAVY;
            case LIGHT -> DODGE_CHANCE_LIGHT;
            case BALANCED -> DODGE_CHANCE_BALANCED;
        };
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
        messages.add("═════ A " + currentEnemy.getName() + " blocks your path! ═════");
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
        int enemyMaxStamina = ENEMY_BASE_STAMINA + (playerLevel * ENEMY_STAMINA_PER_LEVEL);
        
        // Enemy name based on level
        String enemyName = "Level " + playerLevel + " Monster";
        
        // Create enemy with stamina management
        Enemy enemy = new Enemy(enemyName, enemyHp, enemyDamage, coinReward, enemyMaxStamina, session);
        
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
        int enemyStamina = enemy.getCurrentStamina() != null ? enemy.getCurrentStamina() : 0;
        int enemyMaxStamina = enemy.getMaxStamina() != null ? enemy.getMaxStamina() : ENEMY_BASE_STAMINA;
        
        String healthBar = buildHealthBar(enemyHp, enemyMaxHp, 20);
        String staminaBar = buildHealthBar(enemyStamina, enemyMaxStamina, 15);
        
        status.add("  Enemy HP:      " + enemyHp + "/" + enemyMaxHp + " " + healthBar);
        status.add("  Enemy Stamina: " + enemyStamina + "/" + enemyMaxStamina + " " + staminaBar);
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
        menu.add("  ATTACK              │  Always hits                (-" + ATTACK_STAMINA_COST + " stamina)");
        menu.add("  DODGE [left/right]  │  Heals ~10% max HP (min 15) (-" + DODGE_STAMINA_COST + " stamina)");
        menu.add("  REST                │  Recover ~25% max stamina   (min 30, enemy attacks)");
        
        return menu;
    }
}