package com.questgpt.backend.entity;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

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
 * Item.java
 * 
 * Represents one row in items table
 * Instance of an item owned by a player (references ItemStats template)
 * Tracks purchase history and equipped status
 */
@Entity
@Table(name = "items")
public class Item {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private GameSession gameSession;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_stats_id", nullable = false)
    private ItemStats itemStats;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_event_id")
    private ShopEvent shopEvent;
    
    @Column(name = "price_paid", nullable = false)
    private Integer pricePaid;
    
    @Column(nullable = false)
    private Boolean equipped = false;
    
    @Column(name = "acquired_at")
    private LocalDateTime acquiredAt;
    
    @PrePersist
    protected void onCreate() {
        acquiredAt = LocalDateTime.now();
    }
    
    // Constructors
    public Item() {}
    
    public Item(GameSession gameSession, ItemStats itemStats, Integer pricePaid) {
        this.gameSession = gameSession;
        this.itemStats = itemStats;
        this.pricePaid = pricePaid;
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
    
    public ItemStats getItemStats() {
        return itemStats;
    }
    
    public void setItemStats(ItemStats itemStats) {
        this.itemStats = itemStats;
    }
    
    public ShopEvent getShopEvent() {
        return shopEvent;
    }
    
    public void setShopEvent(ShopEvent shopEvent) {
        this.shopEvent = shopEvent;
    }
    
    public Integer getPricePaid() {
        return pricePaid;
    }
    
    public void setPricePaid(Integer pricePaid) {
        this.pricePaid = pricePaid;
    }
    
    public Boolean getEquipped() {
        return equipped;
    }
    
    public void setEquipped(Boolean equipped) {
        this.equipped = equipped;
    }
    
    public LocalDateTime getAcquiredAt() {
        return acquiredAt;
    }
    
    public void setAcquiredAt(LocalDateTime acquiredAt) {
        this.acquiredAt = acquiredAt;
    }
}

