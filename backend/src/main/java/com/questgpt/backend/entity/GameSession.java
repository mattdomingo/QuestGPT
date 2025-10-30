/**
 * GameSession.java
 * 
 * JPA Entity representing the game_sessions table in the database.
 * This entity stores complete game state for each player session,
 * including stats, progress, and session management data.
 * 
 * Primary Purpose:
 * - Track individual player game sessions
 * - Store player stats and progress
 * - Enable session-based authentication via unique tokens
 * - Support game state persistence and recovery
 * 
 * Database Schema:
 * - id: Auto-incrementing primary key (internal use)
 * - session_token: Unique random token (external API identifier)
 * - Player stats: HP, damage, speed, coins
 * - Game progress: phase, level, enemies defeated
 * - Session lifecycle: created, last active, expires timestamps
 */

package com.questgpt.backend.entity;

import java.time.LocalDateTime;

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
    
    @Column(nullable = false)
    private Integer coins = 0;
    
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


    // CHANGES TO GAMESESSION //
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "enemy_id")
    private Enemy enemy;

    @OneToMany(mappedBy = "session", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InventoryItem> inventory = new ArrayList<>();

    public Enemy getEnemy() { return enemy; }
    public void setEnemy(Enemy enemy) { this.enemy = enemy; }

    public List<InventoryItem> getInventory() { return inventory; }
    public void setInventory(List<InventoryItem> inventory) { this.inventory = inventory; }

    public void addInventoryItem(InventoryItem item) {
        inventory.add(item);
        item.setSession(this);
    }
    public void removeInventoryItem(InventoryItem item) {
        inventory.remove(item);
        item.setSession(null);
    }
    // END CHANGES TO GAMESESSION //


    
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
    }
    
    @PreUpdate
    protected void onUpdate() {
        lastActiveAt = LocalDateTime.now();
    }
    
    // Build Type Enum
    public enum BuildType {
        Heavy,    // High HP, High Damage, Slow
        Light,    // Low HP, Low Damage, Fast
        Balanced  // Moderate HP, Damage, and Speed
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
    private void initializeStats(BuildType type) {
        switch (type) {
            case Heavy -> {
                this.maxHp = 150;
                this.currentHp = 150;
                this.damage = 25;
                this.speed = 5;
            }
            case Light -> {
                this.maxHp = 80;
                this.currentHp = 80;
                this.damage = 15;
                this.speed = 20;
            }
            case Balanced -> {
                this.maxHp = 100;
                this.currentHp = 100;
                this.damage = 20;
                this.speed = 12;
            }
        }
        this.coins = 50; // Starting coins for all builds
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
}

