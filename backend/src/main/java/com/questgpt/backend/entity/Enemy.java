package com.questgpt.backend.entity;

import jakarta.persistence.*;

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
    private int hp;

    //enemy health stamina
    @Column(nullable = false)
    private int stamina;

    //enemy damage
    @Column(nullable = false)
    private int damage;

    //how many coins the enemy gives when defeated
    @Column(nullable = false)
    private int coins; // = 10 * level or something

    //enemy level - could be used to scale difficulty
    // @Column(nullable = false)
    // private int level;

    //foreign key to GameSession
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private GameSession gameSession;

    //constructors
    public Enemy(){}

    public Enemy(String name, int hp, int stamina, int damage, int coins) {
        this.name = name;
        this.hp = hp;
        this.stamina = stamina;
        this.damage = damage;
        this.coins = coins;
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

    public int getLevel() {
        return level;
    }
    public void setLevel(int level) {
        this.level = level;
    }

    public int getHp() {
        return healthPoints;
    }
    public void setHp(int healthPoints) {
        this.healthPoints = healthPoints;
    }

    public int getDamage() {
        return damage;
    }
    public void setDamage(int damage) {
        this.damage = damage;
    }


}