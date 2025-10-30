package com.questgpt.backend.entity;

import jakarta.persistence.*;

/**
 * Represents one row in store_items table
 * Less useful if store items are not the same each session
 */
@Entity
@Table(name = "store_items")
public class StoreItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //name
    @Column(nullable = false)
    private String itemName;

    //type (WEAPON, ARMOR, POTION, etc)
    @Column(nullable = false)
    private String itemType;

    //price (to buy)
    @Column(nullable = false)
    private int buyPrice;

    //price (to sell)
    @Column(nullable = false)
    private int sellPrice;

    //constructors
    public StoreItem(){}

    public StoreItem(String itemName, String itemType, int buyPrice, int sellPrice) {
        this.itemName = itemName;
        this.itemType = itemType;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
    }

    //getters and setters
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public String getItemName() {
        return itemName;
    }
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

}   