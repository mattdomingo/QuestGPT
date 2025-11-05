package com.questgpt.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Could consider using buildTypes for enemies
 * Consider adding level to scale difficulty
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

    //enemy stamina
    @Column(nullable = false)
    private Integer stamina;

    //enemy damage
    @Column(nullable = false)
    private Integer damage;

    //enemy speed
    @Column(nullable = false)
    private Integer speed;

    //how many coins the enemy gives when defeated
    @Column(nullable = false)
    private Integer coins;

    //foreign key to GameSession
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private GameSession gameSession; //references the game session that the enemy belongs to

    //constructors
    public Enemy(){}

    public Enemy(String name, Integer hp, Integer stamina, Integer damage, Integer speed, Integer coins, GameSession gameSession) {
        this.name = name;
        this.hp = hp;
        this.stamina = stamina;
        this.damage = damage;
        this.speed = speed;
        this.coins = coins;
        this.gameSession = gameSession;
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

    public Integer getStamina() {
        return stamina;
    }
    public void setStamina(Integer stamina) {
        this.stamina = stamina;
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

    public GameSession getGameSession() {
        return gameSession;
    }
    public void setGameSession(GameSession gameSession) {
        this.gameSession = gameSession;
    }
}