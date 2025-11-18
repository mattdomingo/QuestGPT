/**
 * ActionParser.java
 * 
 * Utility class for parsing natural language user input to determine action intent.
 * Similar to NaturalLanguageParser but for in-game actions (fight, shop, continue, etc.)
 * 
 * Primary Purpose:
 * - Parse player commands during gameplay
 * - Determine intent: FIGHT, SHOP, CONTINUE, or UNKNOWN
 * - Use simple keyword matching for reliable intent detection
 * 
 * Parsing Strategy:
 * - CONTINUE keywords: continue, next, proceed, onward, forward, advance, progress
 * - FIGHT keywords: attack, fight, battle, combat, hit, strike, engage
 * - SHOP keywords: buy, shop, purchase, store, merchant, trade
 * - Returns UNKNOWN if no keywords match
 * 
 * This enables the ActionCoordinator to route requests to appropriate service handlers.
 */

package com.questgpt.backend.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ActionParser {
    
    // Private constructor to prevent instantiation of utility class
    private ActionParser() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }
    
    // Action intent types
    public enum ActionIntent {
        FIGHT,
        SHOP,
        CONTINUE,
        UNKNOWN
    }
    
    // Result class to hold parsed action data
    public static class ParsedAction {
        private final ActionIntent intent;
        private final String originalInput;
        
        public ParsedAction(ActionIntent intent, String originalInput) {
            this.intent = intent;
            this.originalInput = originalInput;
        }
        
        public ActionIntent getIntent() {
            return intent;
        }
        
        public String getOriginalInput() {
            return originalInput;
        }
        
        public boolean isValid() {
            return intent != ActionIntent.UNKNOWN;
        }
        
        public String getUnknownMessage() {
            return "I don't understand that action. Try 'attack' to fight or 'shop' to visit the store.";
        }
    }
    
    // Patterns for action intent detection
    private static final Pattern[] FIGHT_PATTERNS = {
        Pattern.compile("\\b(attack|fight|battle|combat|hit|strike|engage)\\b", Pattern.CASE_INSENSITIVE)
    };
    
    private static final Pattern[] SHOP_PATTERNS = {
        Pattern.compile("\\b(buy|shop|purchase|store|merchant|trade)\\b", Pattern.CASE_INSENSITIVE)
    };
    
    private static final Pattern[] CONTINUE_PATTERNS = {
        Pattern.compile("\\b(continue|next|proceed|onwards?|forward|advance|progress)\\b", Pattern.CASE_INSENSITIVE)
    };
    
    /**
     * Parse user input to determine action intent
     * 
     * @param input Raw user input string
     * @return ParsedAction containing intent and original input
     */
    public static ParsedAction parse(String input) {
        if (input == null || input.trim().isEmpty()) {
            return new ParsedAction(ActionIntent.UNKNOWN, input);
        }
        
        String normalizedInput = input.toLowerCase().trim();
        
        // Check for CONTINUE intent first (most specific for story/reward phases)
        if (matchesAnyPattern(normalizedInput, CONTINUE_PATTERNS)) {
            return new ParsedAction(ActionIntent.CONTINUE, input);
        }
        
        // Check for FIGHT intent
        if (matchesAnyPattern(normalizedInput, FIGHT_PATTERNS)) {
            return new ParsedAction(ActionIntent.FIGHT, input);
        }
        
        // Check for SHOP intent
        if (matchesAnyPattern(normalizedInput, SHOP_PATTERNS)) {
            return new ParsedAction(ActionIntent.SHOP, input);
        }
        
        // No match found
        return new ParsedAction(ActionIntent.UNKNOWN, input);
    }
    
    /**
     * Helper method to check if input matches any of the given patterns
     */
    private static boolean matchesAnyPattern(String input, Pattern[] patterns) {
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(input);
            if (matcher.find()) {
                return true;
            }
        }
        return false;
    }
}

