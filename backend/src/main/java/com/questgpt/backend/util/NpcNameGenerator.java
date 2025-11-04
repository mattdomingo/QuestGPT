package com.questgpt.backend.util;

import java.util.List;
import java.util.Random;

/**
 * NpcNameGenerator.java
 * 
 * Utility class for generating random NPC merchant names.
 * Uses a predefined list of fantasy-style merchant names for consistency.
 * 
 * Primary Purpose:
 * - Provide random but thematic names for shop NPCs
 * - Avoid LLM overhead for simple name generation
 * - Ensure names are consistent with fantasy RPG setting
 * 
 * Usage:
 * String npcName = NpcNameGenerator.getRandomName();
 */
public class NpcNameGenerator {
    
    // Private constructor to prevent instantiation of utility class
    private NpcNameGenerator() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }
    
    // Static random instance for name selection
    private static final Random RANDOM = new Random();
    
    // Predefined list of fantasy merchant names
    private static final List<String> MERCHANT_NAMES = List.of(
        "Garrick",
        "Elara",
        "Thorne",
        "Mirelle",
        "Borin",
        "Lyssa",
        "Aldric",
        "Seraphina",
        "Kael",
        "Rowena",
        "Dravin",
        "Isolde",
        "Magnus",
        "Celeste",
        "Brynn",
        "Tavian",
        "Nessa",
        "Corvin",
        "Mira",
        "Aldwin",
        "Sable",
        "Torin",
        "Vesper",
        "Gideon",
        "Astrid",
        "Roran",
        "Linnea",
        "Caspian",
        "Faye",
        "Balthazar"
    );
    
    /**
     * Get a random merchant name from the predefined list
     * 
     * @return Randomly selected fantasy merchant name
     */
    public static String getRandomName() {
        int index = RANDOM.nextInt(MERCHANT_NAMES.size());
        return MERCHANT_NAMES.get(index);
    }
    
    /**
     * Get the total number of available names
     * Useful for testing or display purposes
     * 
     * @return Number of names in the list
     */
    public static int getNameCount() {
        return MERCHANT_NAMES.size();
    }
}

