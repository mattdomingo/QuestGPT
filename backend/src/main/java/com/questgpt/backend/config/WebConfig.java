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
        registry.addMapping("/api/**") // This is the path that will be allowed to be accessed
                .allowedOrigins("http://localhost:3000")  // This is the origin that will be allowed to be accessed
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // This is the method that will be allowed to be accessed
                .allowedHeaders("*") // This is the header that will be allowed to be accessed
                .allowCredentials(true); // This is the credential that will be allowed to be accessed
    }
}

