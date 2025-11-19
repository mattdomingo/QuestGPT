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
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.BattleEventRepository;
import com.questgpt.backend.repository.EnemyRepository;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import com.questgpt.backend.repository.ShopEventRepository;
import com.questgpt.backend.util.Mappers;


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
    private final ShopEventRepository shopRepo;
    
    public FightService(GameSessionRepository sessionRepo,
                       EnemyRepository enemyRepo,
                       BattleEventRepository battleRepo,
                       ItemRepository itemRepo,
                       ShopEventRepository shopRepo) {
        this.sessionRepo = sessionRepo;
        this.enemyRepo = enemyRepo;
        this.battleRepo = battleRepo;
        this.itemRepo = itemRepo;
        this.shopRepo = shopRepo;
    }
    
    /**
     * Handle a fight action command from the player
     * 
     * @param token Session token for authentication
     * @param command Fight command (ATTACK, DODGE, REST, SWITCH_WEAPON)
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
        
        processBattle(session, currentEnemy, command);
        List<String> messages = buildFightStatusMessages(session, currentEnemy);
        
        // 5. Check for victory/defeat
        boolean battleEnded = false;
        boolean playerWon = false;
        
        if (currentEnemy.getHp() <= 0) {
            battleEnded = true;
            playerWon = true;
            messages.add("Victory! You defeated " + currentEnemy.getName());
        } else if (session.getCurrentHp() <= 0) {
            battleEnded = true;
            playerWon = false;
            messages.add("Defeat! You were defeated by " + currentEnemy.getName());
            session.setCurrentPhase(GameSession.GamePhase.GAME_OVER);
            
            // Retrieve inventory before cleanup for the final view
            List<Item> inventory = itemRepo.findByGameSession(session);
            
            // Clean up session data
            cleanupSession(session);
            
            // Return final view with GAME_OVER phase
            return Mappers.toSessionView(session, messages, inventory, new ArrayList<>(), currentEnemy);
        }
        
        // 6. Record battle event if battle concluded
        if (battleEnded) {
            // Calculate total damage dealt and taken during battle
            int damageDealt = currentEnemy.getHp() <= 0 ? 100 : 50; // Placeholder calculation
            int damageTaken = session.getMaxHp() - session.getCurrentHp();
            recordBattle(session, currentEnemy, damageDealt, damageTaken, playerWon);
            
            if (playerWon) {
                // Transition to reward phase after victory
                session.setCurrentPhase(GameSession.GamePhase.REWARD);
            }
        }
        
        // Save updated session state
        sessionRepo.save(session);
        
        List<Item> inventory = itemRepo.findByGameSession(session);
        return Mappers.toSessionView(session, messages, inventory, new ArrayList<>(), currentEnemy);
    }
    
    private void cleanupSession(GameSession session) {
        // 1. Delete BattleEvents (references Session and Enemy)
        List<BattleEvent> battles = battleRepo.findByGameSessionOrderByBattleTimeDesc(session);
        battleRepo.deleteAll(battles);
        
        // 2. Delete Items (references Session and ShopEvent)
        List<Item> items = itemRepo.findByGameSession(session);
        itemRepo.deleteAll(items);
        
        // 3. Delete ShopEvents (references Session)
        List<ShopEvent> shops = shopRepo.findByGameSession(session);
        shopRepo.deleteAll(shops);
        
        // 4. Delete Enemies (references Session)
        List<Enemy> enemies = enemyRepo.findByGameSession(session);
        enemyRepo.deleteAll(enemies);
        
        // 5. Delete GameSession
        sessionRepo.delete(session);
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
        List<String> messages = buildFightStatusMessages(session, currentEnemy);
        
        return Mappers.toSessionView(session, messages, inventory, new ArrayList<>(), currentEnemy);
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
     * TODO: Improve fight mechanics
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
                // TODO: get rid of this or figure out a equip function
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
        int coinsEarned = victory ? (enemy.getCoins() == null ? 0 : enemy.getCoins()) : 0;
        
        // 3. Update session stats (enemies_defeated, coins)
        if (victory) {
            // Increment enemies defeated counter
            int defeated = session.getEnemiesDefeated() == null ? 0 : session.getEnemiesDefeated();
            session.setEnemiesDefeated(defeated + 1);
            
            // Award coins to player
            int currentCoins = session.getCoins() == null ? 0 : session.getCoins();
            session.setCoins(currentCoins + coinsEarned);
            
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
        // Persist battle record to database for history tracking
        sessionRepo.save(session);
        return battleRepo.save(battleEvent);
    }
    private Enemy getOrSpawnEnemy(GameSession session) {
        return enemyRepo.findByGameSession(session).stream()
            .filter(e -> e.getHp() > 0)
            .findFirst()
            .orElseGet(() -> spawnEnemy(session));
    }
    
    private List<String> buildFightStatusMessages(GameSession session, Enemy enemy) {
        List<String> status = new ArrayList<>();
        status.add(enemy.getName() + " squares off against you.");
        int enemyHp = enemy.getHp() == null ? 0 : enemy.getHp();
        int playerHp = session.getCurrentHp() == null ? 0 : session.getCurrentHp();
        status.add("Enemy HP: " + Math.max(enemyHp, 0));
        status.add("Your HP: " + Math.max(playerHp, 0));
        return status;
    }
}

