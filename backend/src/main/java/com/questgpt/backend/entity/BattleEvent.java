package com.questgpt.backend.entity;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * BattleEvent.java
 * 
 * Represents one row in battle_events table
 * Records history of battles fought by a player
 * References Enemy entity for enemy stats (instance data)
 */
@Entity
@Table(name = "battle_events")
public class BattleEvent {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @JsonIgnoreProperties({"enemies", "items"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private GameSession gameSession;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enemy_id", nullable = false)
    private Enemy enemy;
    
    @Column(name = "damage_dealt", nullable = false)
    private Integer damageDealt;
    
    @Column(name = "damage_taken", nullable = false)
    private Integer damageTaken;
    
    @Column(nullable = false)
    private Boolean victory;
    
    @Column(name = "coins_earned", nullable = false)
    private Integer coinsEarned;
    
    @Column(name = "battle_time")
    private LocalDateTime battleTime;
    
    @PrePersist
    protected void onCreate() {
        battleTime = LocalDateTime.now();
    }
    
    // Constructors
    public BattleEvent() {}
    
    public BattleEvent(GameSession gameSession, Enemy enemy, Integer damageDealt, 
                      Integer damageTaken, Boolean victory, Integer coinsEarned) {
        this.gameSession = gameSession;
        this.enemy = enemy;
        this.damageDealt = damageDealt;
        this.damageTaken = damageTaken;
        this.victory = victory;
        this.coinsEarned = coinsEarned;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public GameSession getGameSession() {
        return gameSession;
    }
    
    public void setGameSession(GameSession gameSession) {
        this.gameSession = gameSession;
    }
    
    public Enemy getEnemy() {
        return enemy;
    }
    
    public void setEnemy(Enemy enemy) {
        this.enemy = enemy;
    }
    
    public Integer getDamageDealt() {
        return damageDealt;
    }
    
    public void setDamageDealt(Integer damageDealt) {
        this.damageDealt = damageDealt;
    }
    
    public Integer getDamageTaken() {
        return damageTaken;
    }
    
    public void setDamageTaken(Integer damageTaken) {
        this.damageTaken = damageTaken;
    }
    
    public Boolean getVictory() {
        return victory;
    }
    
    public void setVictory(Boolean victory) {
        this.victory = victory;
    }
    
    public Integer getCoinsEarned() {
        return coinsEarned;
    }
    
    public void setCoinsEarned(Integer coinsEarned) {
        this.coinsEarned = coinsEarned;
    }
    
    public LocalDateTime getBattleTime() {
        return battleTime;
    }
    
    public void setBattleTime(LocalDateTime battleTime) {
        this.battleTime = battleTime;
    }
}

