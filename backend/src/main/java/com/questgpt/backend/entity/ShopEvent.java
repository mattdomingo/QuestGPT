package com.questgpt.backend.entity;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.*;

/**
 * ShopEvent.java
 * 
 * Represents one row in shop_events table
 * Records history of shop visits by a player
 * Stores LLM-generated NPC shopkeeper details
 */
@Entity
@Table(name = "shop_events")
public class ShopEvent {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @JsonIgnoreProperties({"enemies", "items"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private GameSession gameSession;
    
    @Column(name = "npc_name")
    private String npcName;
    
    @Column(name = "npc_description", columnDefinition = "TEXT")
    private String npcDescription;
    
    @Column(name = "npc_appearance", columnDefinition = "TEXT")
    private String npcAppearance;
    
    @Column(name = "npc_personality", columnDefinition = "TEXT")
    private String npcPersonality;
    
    @Column(name = "shop_type")
    private String shopType;
    
    @Column(name = "coins_spent", nullable = false)
    private Integer coinsSpent = 0;
    
    @Column(name = "visit_time")
    private LocalDateTime visitTime;
    
    @PrePersist
    protected void onCreate() {
        visitTime = LocalDateTime.now();
    }
    
    // Constructors
    public ShopEvent() {}
    
    public ShopEvent(GameSession gameSession, String npcName, String npcDescription,
                    String npcAppearance, String npcPersonality, String shopType) {
        this.gameSession = gameSession;
        this.npcName = npcName;
        this.npcDescription = npcDescription;
        this.npcAppearance = npcAppearance;
        this.npcPersonality = npcPersonality;
        this.shopType = shopType;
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
    
    public String getNpcName() {
        return npcName;
    }
    
    public void setNpcName(String npcName) {
        this.npcName = npcName;
    }
    
    public String getNpcDescription() {
        return npcDescription;
    }
    
    public void setNpcDescription(String npcDescription) {
        this.npcDescription = npcDescription;
    }
    
    public String getNpcAppearance() {
        return npcAppearance;
    }
    
    public void setNpcAppearance(String npcAppearance) {
        this.npcAppearance = npcAppearance;
    }
    
    public String getNpcPersonality() {
        return npcPersonality;
    }
    
    public void setNpcPersonality(String npcPersonality) {
        this.npcPersonality = npcPersonality;
    }
    
    public String getShopType() {
        return shopType;
    }
    
    public void setShopType(String shopType) {
        this.shopType = shopType;
    }
    
    public Integer getCoinsSpent() {
        return coinsSpent;
    }
    
    public void setCoinsSpent(Integer coinsSpent) {
        this.coinsSpent = coinsSpent;
    }
    
    public LocalDateTime getVisitTime() {
        return visitTime;
    }
    
    public void setVisitTime(LocalDateTime visitTime) {
        this.visitTime = visitTime;
    }
}

