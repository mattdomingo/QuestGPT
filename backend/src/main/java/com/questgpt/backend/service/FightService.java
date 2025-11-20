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
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.BattleEventRepository;
import com.questgpt.backend.repository.EnemyRepository;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ShopEventRepository;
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
    
    private final GameSessionRepository sessionRepo;
    private final EnemyRepository enemyRepo;
    private final BattleEventRepository battleRepo;
    private final ShopEventRepository shopRepo;
    
    public FightService(GameSessionRepository sessionRepo,
                       EnemyRepository enemyRepo,
                       BattleEventRepository battleRepo,
                       ShopEventRepository shopRepo) {
        this.sessionRepo = sessionRepo;
        this.enemyRepo = enemyRepo;
        this.battleRepo = battleRepo;
        this.shopRepo = shopRepo;
    }
    
    /**
     * Handle a fight action command from the player
     * 
     * @param token Session token for authentication
     * @param command Fight command (ATTACK, DODGE, REST)
     * @return SessionView with updated game state
     */
    @Transactional
    public SessionView handleFightAction(String token, FightCommand command) {
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(token);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        
        session.setCurrentPhase(GameSession.GamePhase.FIGHT);
        sessionRepo.save(session);
        
        Enemy currentEnemy = getOrSpawnEnemy(session);
        
        // Calculate actual player damage with equipment bonuses
        int actualPlayerDamage = calculatePlayerDamage(session);
        
        // Process battle turn
        List<String> turnMessages = processBattleTurn(session, currentEnemy, command, actualPlayerDamage);
        
        // Build complete status messages
        List<String> messages = new ArrayList<>();
        messages.addAll(turnMessages);
        messages.addAll(buildFightStatusMessages(session, currentEnemy));
        
        // Check for victory/defeat
        boolean battleEnded = false;
        boolean playerWon = false;
        
        if (currentEnemy.getHp() <= 0) {
            battleEnded = true;
            playerWon = true;
            messages.add("Victory! You defeated " + currentEnemy.getName() + "!");
            messages.add("You earned " + currentEnemy.getCoins() + " coins!");
        } else if (session.getCurrentHp() <= 0) {
            battleEnded = true;
            playerWon = false;
            messages.add("Defeat! You were defeated by " + currentEnemy.getName() + "...");
            session.setCurrentPhase(GameSession.GamePhase.GAME_OVER);
        }
        
        // Record battle event if battle concluded
        if (battleEnded) {
            int totalDamageDealt = currentEnemy.getHp() <= 0 ? 
                (enemyRepo.findById(currentEnemy.getId()).get().getHp()) : 0;
            int totalDamageTaken = session.getMaxHp() - session.getCurrentHp();
            recordBattle(session, currentEnemy, totalDamageDealt, totalDamageTaken, playerWon);
            
            if (playerWon) {
                session.setCurrentPhase(GameSession.GamePhase.REWARD);
            }
        }
        
        sessionRepo.save(session);
        
        List<Item> inventory = itemRepo.findByGameSession(session);
        return Mappers.toSessionView(session, messages, inventory, new ArrayList<>(), currentEnemy);
    }
    
    /**
     * Calculate player's total damage including equipped weapon bonuses
     */
    private int calculatePlayerDamage(GameSession session) {
        int baseDamage = session.getDamage();
        
        // Get equipped weapon
        List<Item> equippedWeapons = itemRepo.findByGameSessionAndEquipped(session, true);
        
        int weaponBonus = 0;
        for (Item item : equippedWeapons) {
            if ("WEAPON".equalsIgnoreCase(item.getItemStats().getItemType())) {
                weaponBonus += item.getItemStats().getDamageBonus();
            }
        }
        
        return baseDamage + weaponBonus;
    }
    
    /**
     * Calculate player's maximum HP including equipped armor bonuses
     */
    private int calculatePlayerMaxHp(GameSession session) {
        int baseMaxHp = session.getMaxHp();
        
        // Get equipped armor
        List<Item> equippedArmor = itemRepo.findByGameSessionAndEquipped(session, true);
        
        int armorBonus = 0;
        for (Item item : equippedArmor) {
            if ("ARMOR".equalsIgnoreCase(item.getItemStats().getItemType())) {
                armorBonus += item.getItemStats().getHpBonus();
            }
        }
        
        // Update session's max HP if armor is equipped
        int newMaxHp = baseMaxHp + armorBonus;
        if (newMaxHp != session.getMaxHp()) {
            session.setMaxHp(newMaxHp);
            // Adjust current HP proportionally if needed
            if (session.getCurrentHp() > newMaxHp) {
                session.setCurrentHp(newMaxHp);
            }
        }
        
        return newMaxHp;
    }
    
    /**
     * Process a single turn of battle
     * Player takes action, then enemy ALWAYS attacks
     * 
     * @param session The game session
     * @param enemy The current enemy
     * @param command The player's action
     * @param playerDamage Player's actual damage (including equipment)
     * @return List of messages describing what happened this turn
     */
    private List<String> processBattleTurn(GameSession session, Enemy enemy, 
                                           FightCommand command, int playerDamage) {
        List<String> messages = new ArrayList<>();
        
        // Recalculate max HP with equipment bonuses
        calculatePlayerMaxHp(session);
        
        boolean playerDodged = false;
        
        // Execute player action
        switch (command.getAction()) {
            case ATTACK:
                // Check stamina
                if (session.getCurrentStamina() < ATTACK_STAMINA_COST) {
                    messages.add("Not enough stamina to attack! You must rest.");
                    messages.add("You are forced to rest due to exhaustion...");
                    // Force rest
                    int newStamina = Math.min(
                        session.getCurrentStamina() + REST_STAMINA_GAIN, 
                        session.getMaxStamina()
                    );
                    session.setCurrentStamina(newStamina);
                    messages.add("Recovered " + REST_STAMINA_GAIN + " stamina (now: " + 
                               newStamina + "/" + session.getMaxStamina() + ")");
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
                    messages.add("Not enough stamina to dodge! You must rest.");
                    messages.add("You are forced to rest due to exhaustion...");
                    // Force rest
                    int newStamina = Math.min(
                        session.getCurrentStamina() + REST_STAMINA_GAIN, 
                        session.getMaxStamina()
                    );
                    session.setCurrentStamina(newStamina);
                    messages.add("Recovered " + REST_STAMINA_GAIN + " stamina (now: " + 
                               newStamina + "/" + session.getMaxStamina() + ")");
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
                
            case SWITCH_WEAPON:
                // TODO: Implement weapon switching
                messages.add("Weapon switching not yet implemented");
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
        
        // Save updated states
        enemyRepo.save(enemy);
        sessionRepo.save(session);
        
        return messages;
    }
    
    /**
     * Present fight status without taking an action (entering combat)
     */
    @Transactional
    public SessionView enterFight(String token) {
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(token);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        
        session.setCurrentPhase(GameSession.GamePhase.FIGHT);
        sessionRepo.save(session);
        
        Enemy currentEnemy = getOrSpawnEnemy(session);
        List<Item> inventory = itemRepo.findByGameSession(session);
        
        List<String> messages = new ArrayList<>();
        messages.add("A wild " + currentEnemy.getName() + " appears!");
        messages.addAll(buildFightStatusMessages(session, currentEnemy));
        messages.add("");
        messages.add("Choose your action:");
        messages.add("• 'attack' - Deal damage (costs 10 stamina)");
        messages.add("• 'dodge' - Avoid enemy's attack (costs 5 stamina)");
        messages.add("• 'rest' - Recover 20 stamina");
        
        return Mappers.toSessionView(session, messages, null, currentEnemy);
    }
    
    /**
     * Spawn a new enemy for the player to fight
     * 
     * @param session The game session to spawn enemy for
     * @return Newly created Enemy entity
     */
    @Transactional
    public Enemy spawnEnemy(GameSession session) {
        int playerLevel = session.getLevel();
        
        // Base stats scale with level
        int enemyHp = 50 + (playerLevel * 10);
        int enemyDamage = 10 + (playerLevel * 2);
        int enemySpeed = 8 + (playerLevel * 1);
        int enemyStamina = 100;
        int coinReward = 20 + (playerLevel * 5);
        
        // Enemy name based on level
        String enemyName = "Level " + playerLevel + " Monster";
        
        Enemy enemy = new Enemy(enemyName, enemyHp, enemyStamina, enemyDamage, 
                               enemySpeed, coinReward, session);
        
        return enemyRepo.save(enemy);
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
        // Calculate coins earned
        int coinsEarned = victory ? (enemy.getCoins() == null ? 0 : enemy.getCoins()) : 0;
        
        // Update session stats
        if (victory) {
            int defeated = session.getEnemiesDefeated() == null ? 0 : session.getEnemiesDefeated();
            session.setEnemiesDefeated(defeated + 1);
            
            int currentCoins = session.getCoins() == null ? 0 : session.getCoins();
            session.setCoins(currentCoins + coinsEarned);
            
            // Level up every 3 enemies
            if (session.getEnemiesDefeated() % 3 == 0) {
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
        
        sessionRepo.save(session);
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
     */
    private List<String> buildFightStatusMessages(GameSession session, Enemy enemy) {
        List<String> status = new ArrayList<>();
        
        int enemyHp = enemy.getHp() == null ? 0 : enemy.getHp();
        int playerHp = session.getCurrentHp() == null ? 0 : session.getCurrentHp();
        
        status.add("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        status.add("BATTLE STATUS");
        status.add("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        status.add("Your HP: " + Math.max(playerHp, 0) + "/" + session.getMaxHp());
        status.add("Your Stamina: " + session.getCurrentStamina() + "/" + session.getMaxStamina());
        status.add("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        status.add(enemy.getName() + " HP: " + Math.max(enemyHp, 0));
        status.add("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        
        return status;
    }
}