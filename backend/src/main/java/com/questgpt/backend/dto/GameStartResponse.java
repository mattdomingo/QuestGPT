/**
 * GameStartResponse.java
 * 
 * Data Transfer Object for game start responses.
 * Represents the data returned to the frontend after successfully
 * starting a new game session.
 * 
 * Primary Purpose:
 * - Return session token for authentication
 * - Provide initial player stats to frontend
 * - Confirm successful game creation
 * 
 * Response Body Example:
 * {
 *   "sessionToken": "xK7DpRw3vN8hF2mL9qT5bU1cY4zA6wE8",
 *   "playerName": "Hero",
 *   "buildType": "Heavy",
 *   "maxHp": 150,
 *   "currentHp": 150,
 *   "damage": 25,
 *   "speed": 5,
 *   "coins": 50
 * }
 */

package com.questgpt.backend.dto;

public class GameStartResponse {
    
    private String sessionToken;
    private String playerName;
    private String buildType;
    private Integer maxHp;
    private Integer currentHp;
    private Integer damage;
    private Integer speed;
    private Integer coins;
    
    // Constructors
    public GameStartResponse() {
    }
    
    public GameStartResponse(String sessionToken, String playerName, String buildType, 
                            Integer maxHp, Integer currentHp, Integer damage, 
                            Integer speed, Integer coins) {
        this.sessionToken = sessionToken;
        this.playerName = playerName;
        this.buildType = buildType;
        this.maxHp = maxHp;
        this.currentHp = currentHp;
        this.damage = damage;
        this.speed = speed;
        this.coins = coins;
    }
    
    // Getters and Setters
    public String getSessionToken() {
        return sessionToken;
    }
    
    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }
    
    public String getPlayerName() {
        return playerName;
    }
    
    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }
    
    public String getBuildType() {
        return buildType;
    }
    
    public void setBuildType(String buildType) {
        this.buildType = buildType;
    }
    
    public Integer getMaxHp() {
        return maxHp;
    }
    
    public void setMaxHp(Integer maxHp) {
        this.maxHp = maxHp;
    }
    
    public Integer getCurrentHp() {
        return currentHp;
    }
    
    public void setCurrentHp(Integer currentHp) {
        this.currentHp = currentHp;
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
}

