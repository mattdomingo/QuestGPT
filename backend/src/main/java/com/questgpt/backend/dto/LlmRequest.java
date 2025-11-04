package com.questgpt.backend.dto;

/**
 * LlmRequest.java
 * 
 * Data Transfer Object for OLLAMA API generate endpoint requests.
 * 
 * Used to send prompts to the OLLAMA LLM instance running on VM.
 * Maps to OLLAMA's /api/generate endpoint request format.
 * 
 * Example JSON:
 * {
 *   "model": "gemma3:1b",
 *   "prompt": "Generate a fantasy shopkeeper description",
 *   "stream": false
 * }
 */
public class LlmRequest {
    
    private String model;
    private String prompt;
    private boolean stream;
    
    // Constructors
    public LlmRequest() {
        this.stream = false; // Default to non-streaming
    }
    
    public LlmRequest(String model, String prompt) {
        this.model = model;
        this.prompt = prompt;
        this.stream = false; // Non-streaming for simpler response handling
    }
    
    public LlmRequest(String model, String prompt, boolean stream) {
        this.model = model;
        this.prompt = prompt;
        this.stream = stream;
    }
    
    // Getters and Setters
    public String getModel() {
        return model;
    }
    
    public void setModel(String model) {
        this.model = model;
    }
    
    public String getPrompt() {
        return prompt;
    }
    
    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }
    
    public boolean isStream() {
        return stream;
    }
    
    public void setStream(boolean stream) {
        this.stream = stream;
    }
    
    @Override
    public String toString() {
        return "LlmRequest{" +
                "model='" + model + '\'' +
                ", prompt='" + prompt + '\'' +
                ", stream=" + stream +
                '}';
    }
}

