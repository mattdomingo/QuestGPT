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
    private String system;
    private String prompt;
    private boolean stream;

    private static final String DEFAULT_SYSTEM = """ 
            You must respond with only the requested content. 
            Do not include phrases like 'Sure', 'Here is', or any filler text.
            Do not preface, summarize, or explain your answer.
            Output only the direct content asked for in the prompt.
            """;

    //initializer to set defaults for constructors.
    private void initDefaults() {
        this.stream = false;
        this.system = DEFAULT_SYSTEM;
    }

    // Constructors
    public LlmRequest() {
        initDefaults();
    }
    
    public LlmRequest(String model, String prompt) {
        this();
        this.model = model;
        this.prompt = prompt;
    }
    
    public LlmRequest(String model, String prompt, boolean stream) {
        this(model, prompt);
        this.stream = stream;
    }

    public LlmRequest(String model, String system, String prompt, boolean stream) {
        this(model, prompt, stream);
        this.prompt = prompt;
    }
    
    // Getters and Setters
    public String getModel() {
        return model;
    }
    
    public void setModel(String model) {
        this.model = model;
    }

    public String getSystem() {
        return system;
    }

    public void setSystem(String system) {
        this.system = system;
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
                ", system='" + system + '\'' +
                ", prompt='" + prompt + '\'' +
                ", stream=" + stream +
                '}';
    }
}

