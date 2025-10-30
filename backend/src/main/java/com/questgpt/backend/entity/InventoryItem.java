package com.questgpt.backend.entity;

import jakarta.persistence.*;
/**
 * Represents one row in inventory_items table
 * Keeps track of what each player owns (per session)
 * Provides all data for the inventory screen
 * Connects each item back to the GameSession it belongs to (foreign key)
 */
@Entity
@Table(name = "inventory_items")
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //name of item
    @Column(nullable = false)
    private String itemName;

    //type of item (WEAPON, ARMOR, POTION, etc)
    @Column(nullable = false)
    private String itemType;

    //price (to buy)
    @Column(nullable = false)
    private int buyPrice;

    //price (to sell)
    @Column(nullable = false)
    private int sellPrice;

    //how many of this item the player has
    @Column(nullable = false)
    private int quantity = 1; //default to 1

    //foreign key to GameSession
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_session_id", nullable = false)
    private GameSession gameSession;

    //constructors
    public InventoryItem(){}

    public InventoryItem(String itemName, String itemType, int buyPrice, int sellPrice, int quantity, GameSession gameSession) {
        this.itemName = itemName;
        this.itemType = itemType;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.quantity = quantity;
        this.gameSession = gameSession;
    }

    //getters and setters
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getItemName() {
        return itemName;}
    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getItemType() {
        return itemType;
    }
    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public int getBuyPrice() {
        return buyPrice;
    }
    public void setBuyPrice(int buyPrice) {
        this.buyPrice = buyPrice;
    }

    public int getSellPrice() {
        return sellPrice;
    }
    public void setSellPrice(int sellPrice) {
        this.sellPrice = sellPrice;
    }

    public int getQuantity() {
        return quantity;
    }
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public GameSession getGameSession() {
        return gameSession;
    }
    public void setGameSession(GameSession gameSession) {
        this.gameSession = gameSession;
    }


}