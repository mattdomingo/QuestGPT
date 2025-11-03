/**
 * ActionResponse.java
 * 
 * Data Transfer Object (DTO) for outgoing action responses from the backend.
 * Wrapper for SessionView that provides a consistent response structure for all game actions.
 * 
 * Primary Purpose:
 * - Returns updated game state after processing player action
 * - Can include error messages if action fails
 * - Provides flexibility to add metadata (timestamps, action confirmations, etc.) in future
 * 
 * Response Structure:
 * - Success: Contains SessionView with updated player/enemy/inventory state
 * - Error: Contains error message with null sessionView
 */

package com.questgpt.backend.dto;

public class ActionResponse {
    
    private SessionView sessionView;
    private String errorMessage;
    
    // Constructors
    public ActionResponse() {}
    
    public ActionResponse(SessionView sessionView) {
        this.sessionView = sessionView;
        this.errorMessage = null;
    }
    
    public ActionResponse(String errorMessage) {
        this.sessionView = null;
        this.errorMessage = errorMessage;
    }
    
    public ActionResponse(SessionView sessionView, String errorMessage) {
        this.sessionView = sessionView;
        this.errorMessage = errorMessage;
    }
    
    // Factory methods for cleaner response creation
    public static ActionResponse success(SessionView sessionView) {
        return new ActionResponse(sessionView);
    }
    
    public static ActionResponse error(String errorMessage) {
        return new ActionResponse(errorMessage);
    }
    
    // Getters and Setters
    public SessionView getSessionView() {
        return sessionView;
    }
    
    public void setSessionView(SessionView sessionView) {
        this.sessionView = sessionView;
    }
    
    public String getErrorMessage() {
        return errorMessage;
    }
    
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
    
    public boolean hasError() {
        return errorMessage != null && !errorMessage.isEmpty();
    }
}

