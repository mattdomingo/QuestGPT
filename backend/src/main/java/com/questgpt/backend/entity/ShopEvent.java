package com.questgpt.backend.entity;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
 * ShopEvent.java
 * 
 * Represents one row in shop_events table
 * Records history of shop visits by a player
 * Stores LLM-generated NPC shopkeeper details
 * 
 * NPC Details:
 * - npc_name: Randomly selected from predefined list
 * - npc_description: LLM-generated full description (appearance, personality, demeanor)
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
    
    @Column(name = "shop_type")
    private String shopType;
    
    @Column(name = "coins_spent", nullable = false)
    private Integer coinsSpent = 0;
    
    @Column(name = "visit_time")
    private LocalDateTime visitTime;

    @ElementCollection
    @CollectionTable(name = "shop_purchased_slots", joinColumns = @JoinColumn(name = "shop_event_id"))
    @Column(name = "slot_index")
    private Set<Integer> purchasedItemIndices = new HashSet<>();
    
    @PrePersist
    protected void onCreate() {
        visitTime = LocalDateTime.now();
    }
    
    // Constructors
    public ShopEvent() {}
    
    public ShopEvent(GameSession gameSession, String npcName, String npcDescription, String shopType) {
        this.gameSession = gameSession;
        this.npcName = npcName;
        this.npcDescription = npcDescription;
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

    public Set<Integer> getPurchasedItemIndices() {
        return purchasedItemIndices;
    }

    public void setPurchasedItemIndices(Set<Integer> purchasedItemIndices) {
        this.purchasedItemIndices = purchasedItemIndices;
    }
}

