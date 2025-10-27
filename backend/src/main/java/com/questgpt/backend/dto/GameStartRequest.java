/**
 * GameStartRequest.java
 * 
 * Data Transfer Object for game start requests.
 * Represents the incoming data when a player starts a new game session.
 * 
 * Primary Purpose:
 * - Encapsulate player's initial game choices
 * - Validate and transfer data from frontend to backend
 * - Decouple API contract from internal entity structure
 * 
 * Request Body Example:
 * {
 *   "playerName": "Hero",
 *   "buildType": "Heavy"
 * }
 */

package com.questgpt.backend.dto;

public class GameStartRequest {
    
    private String playerName;
    private String buildType;  // "Heavy", "Light", or "Balanced"
    
    // Constructors
    public GameStartRequest() {
    }
    
    public GameStartRequest(String playerName, String buildType) {
        this.playerName = playerName;
        this.buildType = buildType;
    }
    
    // Getters and Setters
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
}

