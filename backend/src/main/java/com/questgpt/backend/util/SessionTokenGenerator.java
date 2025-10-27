/**
 * SessionTokenGenerator.java
 * 
 * Utility class for generating secure random session tokens.
 * Uses SecureRandom for cryptographically strong random number generation
 * and Base64 URL-safe encoding for token strings.
 * 
 * Primary Purpose:
 * - Generate unique, unpredictable session tokens
 * - Provide secure authentication tokens for game sessions
 * - Prevent token guessing or enumeration attacks
 * 
 * Token Format:
 * - 32 random bytes (256 bits)
 * - Base64 URL-safe encoded
 * - Approximately 43 characters long
 * - Example: "xK7DpRw3vN8hF2mL9qT5bU1cY4zA6wE8pQr"
 */

package com.questgpt.backend.util;

import java.security.SecureRandom;
import java.util.Base64;

public class SessionTokenGenerator {
    
    private static final SecureRandom secureRandom = new SecureRandom();
    private static final Base64.Encoder base64Encoder = Base64.getUrlEncoder().withoutPadding();
    
    /**
     * Generate a cryptographically secure random session token
     * 
     * @return A unique Base64-encoded token string
     */
    public static String generateToken() {
        byte[] randomBytes = new byte[32]; // 256 bits
        secureRandom.nextBytes(randomBytes);
        return base64Encoder.encodeToString(randomBytes);
    }
    
    // Private constructor to prevent instantiation
    private SessionTokenGenerator() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }
}

