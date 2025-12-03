/**
 * WebConfig.java
 * 
 * Configuration class for web-related settings in the QuestGPT backend application.
 * This class implements WebMvcConfigurer to customize Spring MVC configuration.
 * 
 * Primary Purpose:
 * - Configures Cross-Origin Resource Sharing (CORS) settings to enable the React frontend
 *   (running on http://localhost:3000) to communicate with the backend API endpoints
 * - Allows specific HTTP methods (GET, POST, PUT, DELETE, OPTIONS) for cross-origin requests
 * - Enables credentials to be included in cross-origin requests
 * 
 * This configuration is essential for local development where the frontend and backend
 * run on different ports.
 */

package com.questgpt.backend.config;

import org.springframework.context.annotation.Configuration; // This is a configuration class for the web application
import org.springframework.web.servlet.config.annotation.CorsRegistry; // This is a class that allows you to configure CORS
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer; // This is a class that allows you to configure the web application

@Configuration 
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) { 
        registry.addMapping("/**") // Match ALL paths (API and others)
                .allowedOriginPatterns("*")  // Allow any origin (needed for tunnels/dynamic public URLs)
                .allowedMethods("*") // Allow ALL methods (GET, POST, PUT, DELETE, OPTIONS, etc.)
                .allowedHeaders("*") // Allow ALL headers
                .allowCredentials(true); // Allow credentials
    }
}

