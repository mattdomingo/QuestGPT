package com.questgpt.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Represents one row in enemies table
 * Persisting enemy data
 * Keeps track of enemy types in the game (per session)
 * 
 * Combat mechanics:
 * - Enemy has stamina that limits attacks (must rest when depleted)
 * - Stamina scales with player level: 50 + (10 * level)
 * - Enemy attacks cost 8 stamina, rest recovers 20 stamina
 * - Enemy position field kept for legacy compatibility
 */
@Entity
@Table(name = "enemies")
public class Enemy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //name of enemy
    @Column(nullable = false)
    private String name;

    //enemy hp
    @Column(nullable = false)
    private Integer hp;

    //enemy damage
    @Column(nullable = false)
    private Integer damage;

    //how many coins the enemy gives when defeated
    @Column(nullable = false)
    private Integer coins;
    
    // Stamina for enemy action management
    @Column(name = "current_stamina")
    private Integer currentStamina;
    
    @Column(name = "max_stamina")
    private Integer maxStamina;
    
    // Combat Position (for directional combat - legacy, kept for compatibility)
    @Enumerated(EnumType.STRING)
    @Column(name = "enemy_position", length = 10)
    private Position enemyPosition = Position.CENTER;

    //foreign key to GameSession
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private GameSession gameSession; //references the game session that the enemy belongs to

    //constructors
    public Enemy(){}

    public Enemy(String name, Integer hp, Integer damage, Integer coins, GameSession gameSession) {
        this.name = name;
        this.hp = hp;
        this.damage = damage;
        this.coins = coins;
        this.gameSession = gameSession;
        this.enemyPosition = Position.CENTER;
        // Default stamina values - should be set by FightService based on level
        this.currentStamina = 50;
        this.maxStamina = 50;
    }
    
    public Enemy(String name, Integer hp, Integer damage, Integer coins, Integer maxStamina, GameSession gameSession) {
        this.name = name;
        this.hp = hp;
        this.damage = damage;
        this.coins = coins;
        this.gameSession = gameSession;
        this.enemyPosition = Position.CENTER;
        this.maxStamina = maxStamina;
        this.currentStamina = maxStamina;
    }

    //getters and setters
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }

    public Integer getHp() {
        return hp;
    }
    public void setHp(Integer hp) {
        this.hp = hp;
    }

    public Integer getDamage() {
        return damage;
    }
    public void setDamage(Integer damage) {
        this.damage = damage;
    }

    public Integer getCoins() {
        return coins;
    }
    public void setCoins(Integer coins) {
        this.coins = coins;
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
    
    public Position getEnemyPosition() {
        return enemyPosition;
    }
    public void setEnemyPosition(Position enemyPosition) {
        this.enemyPosition = enemyPosition;
    }

    public GameSession getGameSession() {
        return gameSession;
    }
    public void setGameSession(GameSession gameSession) {
        this.gameSession = gameSession;
    }
}