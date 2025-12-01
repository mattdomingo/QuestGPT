/**
 * NaturalLanguageRequest.java
 * 
 * Data Transfer Object (DTO) for incoming natural language requests from the frontend.
 * This class encapsulates the data sent by the client when making a natural language request
 * to the backend API.
 * 
 * Primary Purpose:
 * - Represents the structure of data received in POST requests to /api/natural-language
 * - Contains a message field to carry information from the frontend
 * - Provides automatic JSON deserialization through Spring Boot's request body mapping
 * - Includes standard getters/setters for data access and manipulation
 * 
 * This DTO is used by NaturalLanguageController to receive and process client requests.
 */

package com.questgpt.backend.dto;

public class NaturalLanguageRequest {
    
    private String userInput;
    private String previousName; // Name captured in previous step (for multi-step initialization)

    public NaturalLanguageRequest() {
    }

    public NaturalLanguageRequest(String userInput) {
        this.userInput = userInput;
    }
    
    public NaturalLanguageRequest(String userInput, String previousName) {
        this.userInput = userInput;
        this.previousName = previousName;
    }
    
    public String getUserInput() {
        return userInput;
    }

    public void setUserInput(String userInput) {
        this.userInput = userInput;
    }
    
    public String getPreviousName() {
        return previousName;
    }
    
    public void setPreviousName(String previousName) {
        this.previousName = previousName;
    }
}
