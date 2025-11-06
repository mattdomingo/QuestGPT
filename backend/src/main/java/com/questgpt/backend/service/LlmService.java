package com.questgpt.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.questgpt.backend.config.LlmConfig;
import com.questgpt.backend.dto.LlmRequest;
import com.questgpt.backend.dto.LlmResponse;

/**
 * LlmService.java
 * 
 * Service layer for OLLAMA LLM integration.
 * Handles generation of dynamic NPC descriptions for shop encounters.
 * 
 * Primary Responsibilities:
 * - Generate contextual NPC descriptions using OLLAMA API
 * - Build appropriate prompts based on game context (shop type, player level)
 * - Implement fallback strategy when LLM is unreachable
 * - Log all LLM interactions for debugging and monitoring
 * 
 * Fallback Strategy:
 * If OLLAMA is unreachable, returns hardcoded placeholder text and logs warning.
 * This ensures the game continues functioning even if LLM service is down.
 */
@Service
public class LlmService {
    
    private static final Logger logger = LoggerFactory.getLogger(LlmService.class);
    
    // Fallback description when LLM is unreachable
    private static final String FALLBACK_DESCRIPTION = 
        "A weathered merchant with keen eyes stands behind the counter, carefully arranging their wares. " +
        "They seem experienced in their trade.";
    
    private final RestTemplate llmRestTemplate;
    private final LlmConfig llmConfig;
    
    @Autowired
    public LlmService(@Qualifier("llmRestTemplate") RestTemplate llmRestTemplate, 
                      LlmConfig llmConfig) {
        this.llmRestTemplate = llmRestTemplate;
        this.llmConfig = llmConfig;
    }
    
    /**
     * Generate NPC shopkeeper description using OLLAMA LLM
     * 
     * Creates a contextual prompt based on shop type and player level,
     * then calls OLLAMA API to generate unique NPC description.
     * 
     * @param shopType Type of shop (e.g., "General", "Weapons", "Armor")
     * @param playerLevel Current player level for context
     * @return Generated NPC description, or fallback text if LLM unavailable
     */
    public String generateNpcDescription(String shopType, int playerLevel) {
        try {
            logger.info("Generating NPC description for {} shop (player level {})", shopType, playerLevel);
            
            // Build contextual prompt
            String prompt = buildPrompt(shopType, playerLevel);
            
            // Create request to OLLAMA API
            LlmRequest request = new LlmRequest(llmConfig.getLlmModel(), prompt);
            
            // Call OLLAMA generate endpoint
            String endpoint = llmConfig.getLlmBaseUrl() + "/api/generate";
            logger.debug("Calling OLLAMA API at: {}", endpoint);
            
            LlmResponse response = llmRestTemplate.postForObject(
                endpoint, 
                request, 
                LlmResponse.class
            );
            
            // Validate response
            if (response == null || response.getResponse() == null || response.getResponse().trim().isEmpty()) {
                logger.warn("LLM returned empty response, using fallback");
                return FALLBACK_DESCRIPTION;
            }
            
            String description = response.getResponse().trim();
            logger.info("Successfully generated NPC description ({} characters)", description.length());
            logger.debug("Generated description: {}", description);
            
            return description;
            
        } catch (Exception e) {
            // Log error and return fallback
            logger.warn("Failed to generate NPC description via LLM: {}. Using fallback description.", 
                       e.getMessage());
            logger.debug("LLM error details", e);
            return FALLBACK_DESCRIPTION;
        }
    }
    
    /**
     * Build contextual prompt for NPC generation
     * 
     * Creates a structured prompt that guides the LLM to generate
     * appropriate NPC descriptions based on game context.
     * 
     * @param shopType Type of shop
     * @param playerLevel Player's current level
     * @return Formatted prompt string
     */
    private String buildPrompt(String shopType, int playerLevel) {
        return String.format(
            "Generate a fantasy RPG shopkeeper description for a %s shop. " +
            "The player is level %d. " +
            "Describe the shopkeeper's appearance, personality, and demeanor in 2-3 sentences. " +
            "Make it vivid and engaging, but concise.",
            shopType,
            playerLevel
        );
    }
    
    /**
     * Get fallback description
     * Useful for testing or debugging purposes
     * 
     * @return The hardcoded fallback description
     */
    public String getFallbackDescription() {
        return FALLBACK_DESCRIPTION;
    }
}

