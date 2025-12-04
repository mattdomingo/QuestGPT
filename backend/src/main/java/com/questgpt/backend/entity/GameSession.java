/**
 * GameSession.java
 * 
 * JPA Entity representing the game_sessions table in the database.
 * This entity stores complete game state for each player session,
 * including stats, progress, session management data, and combat position.
 * 
 * Primary Purpose:
 * - Track individual player game sessions
 * - Store player stats and progress
 * - Enable session-based authentication via unique tokens
 * - Support game state persistence and recovery
 * - Track player position in directional combat
 * 
 * Database Schema:
 * - id: Auto-incrementing primary key (internal use)
 * - session_token: Unique random token (external API identifier)
 * - Player stats: HP, damage,coins, stamina
 * - Combat: player_position (LEFT, CENTER, RIGHT)
 * - Game progress: phase, level, enemies defeated
 * - Session lifecycle: created, last active, expires timestamps
 */

package com.questgpt.backend.entity;

import java.time.LocalDateTime;

import com.questgpt.backend.util.ItemFactory;
import com.questgpt.backend.util.ItemFactory.ItemAttributes;
import com.questgpt.backend.util.ItemFactory.ItemType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "game_sessions")
public class GameSession {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    // Session Management
    @Column(name = "session_token", nullable = false, unique = true, length = 64)
    private String sessionToken;
    
    @Column(name = "is_active")
    private Boolean isActive = true;
    
    // Player Identity
    @Column(name = "player_name", nullable = false, length = 50)
    private String playerName;
    
    // Character Build
    @Enumerated(EnumType.STRING)
    @Column(name = "build_type", nullable = false, length = 20)
    private BuildType buildType;
    
    // Core Stats
    @Column(name = "current_hp", nullable = false)
    private Integer currentHp;
    
    @Column(name = "max_hp", nullable = false)
    private Integer maxHp;
    
    @Column(nullable = false)
    private Integer damage;
    
    @Column(nullable = false)
    private Integer speed;
    
    @Column(name = "current_stamina", nullable = false)
    private Integer currentStamina;
    
    @Column(name = "max_stamina", nullable = false)
    private Integer maxStamina = 100;
    
    @Column(nullable = false)
    private Integer coins = 0;

    // Combat Position
    @Enumerated(EnumType.STRING)
    @Column(name = "player_position", length = 10)
    private Position playerPosition = Position.CENTER;

    // Item Levels
    @Column(name = "weapon_level", nullable = false)
    private Integer weaponLevel = 1;

    @Column(name = "armor_level", nullable = false)
    private Integer armorLevel = 1;

    @Column(name = "gem_level", nullable = false)
    private Integer gemLevel = 1;

    // Healing Purchase Counts (for price scaling)
    @Column(name = "heal_purchase_count", nullable = false)
    private Integer healPurchaseCount = 0;

    @Column(name = "stamina_purchase_count", nullable = false)
    private Integer staminaPurchaseCount = 0;
    
    // Game Progress
    @Enumerated(EnumType.STRING)
    @Column(name = "current_phase", length = 20)
    private GamePhase currentPhase = GamePhase.WELCOME;
    
    @Column(nullable = false)
    private Integer level = 1;
    
    @Column(name = "enemies_defeated")
    private Integer enemiesDefeated = 0;
    
    // Session Lifecycle
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "last_active_at")
    private LocalDateTime lastActiveAt;
    
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
    
    // Lifecycle hooks
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        lastActiveAt = LocalDateTime.now();
        expiresAt = LocalDateTime.now().plusHours(24);
        
        // Initialize stats based on build type if not already set
        if (currentHp == null && buildType != null) {
            initializeStats(buildType);
        }
        
        // Initialize player position to CENTER
        if (playerPosition == null) {
            playerPosition = Position.CENTER;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        lastActiveAt = LocalDateTime.now();
    }
    
    // Build Type Enum
    public enum BuildType {
        HEAVY,    // High HP, High Damage, Slow
        LIGHT,    // Low HP, Low Damage, Fast
        BALANCED  // Moderate HP, Damage, and Speed
    }
    
    // Game Phase Enum
    public enum GamePhase {
        WELCOME,
        SHOP,
        FIGHT,
        REWARD,
        GAME_OVER,
        STORY
    }
    
    /**
     * Initialize player stats based on build type
     * 
     * @param type The build type chosen by player
     */
    public void initializeStats(BuildType type) {
        this.weaponLevel = 1;
        this.armorLevel = 1;
        this.gemLevel = 1;
        updateStats();
        this.coins = 50; // Starting coins for all builds
    }

    public void updateStats() {
        if (buildType == null) return;

        // Base stats (Level 1 equivalent without items)
        int baseHp = 0;
        int baseDamage = 0;
        int baseSpeed = 0;
        int baseStamina = 100;

        switch (buildType) {
            case HEAVY:
                baseHp = 115;
                baseDamage = 16;
                baseSpeed = 4;
                break;
            case LIGHT:
                baseHp = 62;
                baseDamage = 10;
                baseSpeed = 14;
                break;
            case BALANCED:
                baseHp = 75;
                baseDamage = 13;
                baseSpeed = 8;
                break;
        }

        // Add scaling for player level (e.g. small boost per level)
        int levelScale = this.level - 1;
        baseHp += levelScale * 5;
        baseDamage += levelScale * 1;
        
        // Get stats from items
        ItemAttributes weapon = ItemFactory.getItemAttributes(buildType, ItemType.WEAPON, weaponLevel);
        ItemAttributes armor = ItemFactory.getItemAttributes(buildType, ItemType.ARMOR, armorLevel);
        ItemAttributes gem = ItemFactory.getItemAttributes(buildType, ItemType.GEM, gemLevel);

        this.maxHp = baseHp + weapon.getHpBonus() + armor.getHpBonus() + gem.getHpBonus();
        this.damage = baseDamage + weapon.getDamageBonus() + armor.getDamageBonus() + gem.getDamageBonus();
        this.speed = baseSpeed + weapon.getSpeedBonus() + armor.getSpeedBonus() + gem.getSpeedBonus();
        this.maxStamina = baseStamina + weapon.getStaminaBonus() + armor.getStaminaBonus() + gem.getStaminaBonus();
        
        // Cap current stats
        if (this.currentHp == null || this.currentHp > this.maxHp) {
            this.currentHp = this.maxHp;
        }
        if (this.currentStamina == null || this.currentStamina > this.maxStamina) {
            this.currentStamina = this.maxStamina;
        }
    }
    
    // Constructors
    public GameSession() {
    }
    
    public GameSession(String sessionToken, String playerName, BuildType buildType) {
        this.sessionToken = sessionToken;
        this.playerName = playerName;
        this.buildType = buildType;
        initializeStats(buildType);
    }
    
    // Getters and Setters
    public Integer getId() {
        return id;
    }
    
    public void setId(Integer id) {
        this.id = id;
    }
    
    public String getSessionToken() {
        return sessionToken;
    }
    
    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }
    
    public Boolean getIsActive() {
        return isActive;
    }
    
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
    
    public String getPlayerName() {
        return playerName;
    }
    
    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }
    
    public BuildType getBuildType() {
        return buildType;
    }
    
    public void setBuildType(BuildType buildType) {
        this.buildType = buildType;
    }
    
    public Integer getCurrentHp() {
        return currentHp;
    }
    
    public void setCurrentHp(Integer currentHp) {
        this.currentHp = currentHp;
    }
    
    public Integer getMaxHp() {
        return maxHp;
    }
    
    public void setMaxHp(Integer maxHp) {
        this.maxHp = maxHp;
    }
    
    public Integer getDamage() {
        return damage;
    }
    
    public void setDamage(Integer damage) {
        this.damage = damage;
    }
    
    public Integer getSpeed() {
        return speed;
    }
    
    public void setSpeed(Integer speed) {
        this.speed = speed;
    }
    
    public Integer getCurrentStamina() {
        return currentStamina;
    }
    
    public void setCurrentStamina(Integer currentStamina) {
        this.currentStamina = currentStamina;
    }
    
    public Integer getMaxStamina() {
        return maxStamina;
    }
    
    public void setMaxStamina(Integer maxStamina) {
        this.maxStamina = maxStamina;
    }
    
    public Position getPlayerPosition() {
        return playerPosition;
    }
    
    public void setPlayerPosition(Position playerPosition) {
        this.playerPosition = playerPosition;
    }
    
    public Integer getCoins() {
        return coins;
    }
    
    public void setCoins(Integer coins) {
        this.coins = coins;
    }
    
    public GamePhase getCurrentPhase() {
        return currentPhase;
    }
    
    public void setCurrentPhase(GamePhase currentPhase) {
        this.currentPhase = currentPhase;
    }
    
    public Integer getLevel() {
        return level;
    }
    
    public void setLevel(Integer level) {
        this.level = level;
    }
    
    public Integer getEnemiesDefeated() {
        return enemiesDefeated;
    }
    
    public void setEnemiesDefeated(Integer enemiesDefeated) {
        this.enemiesDefeated = enemiesDefeated;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getLastActiveAt() {
        return lastActiveAt;
    }
    
    public void setLastActiveAt(LocalDateTime lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }
    
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }
    
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Integer getWeaponLevel() {
        return weaponLevel;
    }

    public void setWeaponLevel(Integer weaponLevel) {
        this.weaponLevel = weaponLevel;
    }

    public Integer getArmorLevel() {
        return armorLevel;
    }

    public void setArmorLevel(Integer armorLevel) {
        this.armorLevel = armorLevel;
    }

    public Integer getGemLevel() {
        return gemLevel;
    }

    public void setGemLevel(Integer gemLevel) {
        this.gemLevel = gemLevel;
    }

    public Integer getHealPurchaseCount() {
        return healPurchaseCount;
    }

    public void setHealPurchaseCount(Integer healPurchaseCount) {
        this.healPurchaseCount = healPurchaseCount;
    }

    public Integer getStaminaPurchaseCount() {
        return staminaPurchaseCount;
    }

    public void setStaminaPurchaseCount(Integer staminaPurchaseCount) {
        this.staminaPurchaseCount = staminaPurchaseCount;
    }
}
