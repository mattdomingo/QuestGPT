package com.questgpt.backend.dto;

/**
 * LlmResponse.java
 * 
 * Data Transfer Object for OLLAMA API generate endpoint responses.
 * 
 * Parses response from OLLAMA LLM instance.
 * Maps to OLLAMA's /api/generate endpoint response format.
 * 
 * Example JSON response:
 * {
 *   "model": "gemma3:1b",
 *   "response": "A weathered merchant with keen eyes...",
 *   "done": true
 * }
 * 
 * Note: OLLAMA may include additional fields (context, total_duration, etc.)
 * but we only need these core fields for our use case.
 */
public class LlmResponse {
    
    private String model;
    private String response;
    private boolean done;
    
    // Constructors
    public LlmResponse() {}
    
    public LlmResponse(String model, String response, boolean done) {
        this.model = model;
        this.response = response;
        this.done = done;
    }
    
    // Getters and Setters
    public String getModel() {
        return model;
    }
    
    public void setModel(String model) {
        this.model = model;
    }
    
    public String getResponse() {
        return response;
    }
    
    public void setResponse(String response) {
        this.response = response;
    }
    
    public boolean isDone() {
        return done;
    }
    
    public void setDone(boolean done) {
        this.done = done;
    }
    
    @Override
    public String toString() {
        return "LlmResponse{" +
                "model='" + model + '\'' +
                ", response='" + response + '\'' +
                ", done=" + done +
                '}';
    }
}

