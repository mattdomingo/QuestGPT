package com.questgpt.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * ItemStats.java
 * 
 * Represents one row in item_stats table
 * Template/blueprint for items with their base stats
 * LLM-generated items reference this as their definition
 */
@Entity
@Table(name = "item_stats")
public class ItemStats {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "item_name", nullable = false)
    private String itemName;
    
    @Column(name = "item_type", nullable = false)
    private String itemType;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(name = "damage_bonus")
    private Integer damageBonus = 0;
    
    @Column(name = "speed_bonus")
    private Integer speedBonus = 0;
    
    @Column(name = "hp_bonus")
    private Integer hpBonus = 0;
    
    @Column(name = "stamina_bonus")
    private Integer staminaBonus = 0;
    
    @Column(name = "base_cost", nullable = false)
    private Integer baseCost;
    
    @Column(name = "level_generated")
    private Integer levelGenerated;
    
    @Column(name = "generated_at")
    private LocalDateTime generatedAt;
    
    @PrePersist
    protected void onCreate() {
        generatedAt = LocalDateTime.now();
    }
    
    // Constructors
    public ItemStats() {}
    
    public ItemStats(String itemName, String itemType, String description, 
                     Integer damageBonus, Integer speedBonus, 
                     Integer hpBonus, Integer staminaBonus, Integer baseCost, Integer levelGenerated) {
        this.itemName = itemName;
        this.itemType = itemType;
        this.description = description;
        this.damageBonus = damageBonus;
        this.speedBonus = speedBonus;
        this.hpBonus = hpBonus;
        this.staminaBonus = staminaBonus;
        this.baseCost = baseCost;
        this.levelGenerated = levelGenerated;
    }
    
    // Getters and Setters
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
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public Integer getDamageBonus() {
        return damageBonus;
    }
    
    public void setDamageBonus(Integer damageBonus) {
        this.damageBonus = damageBonus;
    }
    
    public Integer getSpeedBonus() {
        return speedBonus;
    }
    
    public void setSpeedBonus(Integer speedBonus) {
        this.speedBonus = speedBonus;
    }
    
    public Integer getHpBonus() {
        return hpBonus;
    }
    
    public void setHpBonus(Integer hpBonus) {
        this.hpBonus = hpBonus;
    }
    
    public Integer getStaminaBonus() {
        return staminaBonus;
    }
    
    public void setStaminaBonus(Integer staminaBonus) {
        this.staminaBonus = staminaBonus;
    }
    
    public Integer getBaseCost() {
        return baseCost;
    }
    
    public void setBaseCost(Integer baseCost) {
        this.baseCost = baseCost;
    }
    
    public Integer getLevelGenerated() {
        return levelGenerated;
    }
    
    public void setLevelGenerated(Integer levelGenerated) {
        this.levelGenerated = levelGenerated;
    }
    
    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }
    
    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }
}

