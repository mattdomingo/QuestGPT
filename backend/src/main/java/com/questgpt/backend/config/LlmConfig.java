package com.questgpt.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * LlmConfig.java
 * 
 * Configuration class for OLLAMA LLM integration.
 * Configures connection to OLLAMA instance running on VM for NPC generation.
 * 
 * Connection Method:
 * - Local Dev: SSH tunnel to VM, connect to localhost:11434
 * - On VM: Direct connection to localhost:11434
 * 
 * Configuration Properties:
 * - llm.base-url: OLLAMA API endpoint (default: http://localhost:11434)
 * - llm.model: Model name to use (default: gemma3:1b)
 * - llm.timeout: Request timeout in milliseconds (default: 30000)
 */
@Configuration
public class LlmConfig {
    
    @Value("${llm.base-url:http://localhost:11434}")
    private String llmBaseUrl;
    
    @Value("${llm.model:gemma3:1b}")
    private String llmModel;
    
    @Value("${llm.timeout:30000}")
    private int timeout;
    
    /**
     * Create RestTemplate bean configured for LLM API calls
     * with appropriate timeout settings
     */
    @Bean(name = "llmRestTemplate")
    public RestTemplate llmRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        
        return new RestTemplate(factory);
    }
    
    // Getters for configuration properties
    public String getLlmBaseUrl() {
        return llmBaseUrl;
    }
    
    public String getLlmModel() {
        return llmModel;
    }
    
    public int getTimeout() {
        return timeout;
    }
}

