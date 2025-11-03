/**
 * ActionRequest.java
 * 
 * Data Transfer Object (DTO) for incoming action requests from the frontend.
 * Used by the /api/game/action endpoint to receive player commands during gameplay.
 * 
 * Primary Purpose:
 * - Captures player's natural language input during game phases (FIGHT, SHOP, etc.)
 * - Associates action with player's session via sessionToken
 * - Enables intent parsing to determine what action the player wants to take
 * 
 * This DTO is the entry point for all in-game player actions after session creation.
 */

package com.questgpt.backend.dto;

public class ActionRequest {
    
    private String sessionToken;
    private String userInput;
    
    // Constructors
    public ActionRequest() {}
    
    public ActionRequest(String sessionToken, String userInput) {
        this.sessionToken = sessionToken;
        this.userInput = userInput;
    }
    
    // Getters and Setters
    public String getSessionToken() {
        return sessionToken;
    }
    
    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }
    
    public String getUserInput() {
        return userInput;
    }
    
    public void setUserInput(String userInput) {
        this.userInput = userInput;
    }
}

