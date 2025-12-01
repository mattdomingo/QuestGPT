package com.questgpt.backend.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.questgpt.backend.entity.GameSession.BuildType;

public class NaturalLanguageParser {

    // Private constructor to prevent instantiation of utility class
    private NaturalLanguageParser() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // This is used to store the result of the parse operation
    public static class ParseResult {
        private final String playerName;
        private final BuildType buildType;
        
        // Constructor
        public ParseResult(String playerName, BuildType buildType) {
            this.playerName = playerName;
            this.buildType = buildType;
        }
        
        // Check if the result is valid
        public boolean isValid() {
            return playerName != null && buildType != null;
        }
        
        // Get the missing fields message
        public String getMissingFieldsMessage() {
            List<String> missing = new ArrayList<>();
            
            if (playerName == null) {
                missing.add("player name (try: 'My name is [name]')");
            }
            if (buildType == null) {
                missing.add("build type (Heavy, Light, or Balanced)");
            }
            
            if (missing.isEmpty()) {
                return null;
            }
            
            return "I couldn't find: " + String.join(", ", missing) + 
                   ". Please provide this information to start your adventure.";
        }
        
        public String getPlayerName() {
            return playerName;
        }
        
        public BuildType getBuildType() {
            return buildType;
        }
    }

    // Patterns to extract the player's name from the input
    // Improve ingestion
    private static final Pattern[] NAME_PATTERNS = {
        // Match "my name is X", "name is X", "I'm called X", "call me X"
        Pattern.compile("(?:my name is|name is|i'?m called|call me)\\s+([\\w\\s]+?)(?:\\s+and|\\.|,|$)", Pattern.CASE_INSENSITIVE),
        // Match "I'm X" or "I am X" only when followed by common game-related phrases
        Pattern.compile("(?:i'?m|i am)\\s+([\\w\\s]+?)(?:\\s+and|\\s+with|\\s+using|\\.|,|$)", Pattern.CASE_INSENSITIVE),
        // Match "name: X" or "name X"
        Pattern.compile("name[:\\s]+([\\w\\s]+?)(?:\\s+and|\\.|,|$)", Pattern.CASE_INSENSITIVE)
    };
    
    // Simpler pattern for when we're specifically asking for just a name
    private static final Pattern SIMPLE_NAME_PATTERN = 
        Pattern.compile("^([A-Za-z][A-Za-z\\s]{0,49})$");

    private static final Pattern[] BUILD_TYPE_PATTERNS = {
        // Match build type keywords with word boundaries to avoid partial matches
        Pattern.compile("\\b(heavy)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(light)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(balanced)\\b", Pattern.CASE_INSENSITIVE)
    };

    // Parse the input and return the player's name and build type
    public static ParseResult parse(String input) {
        if (input == null || input.trim().isEmpty()) {
            return new ParseResult(null, null);
        }
        //clean the input
        String lowerInput = input.toLowerCase();
        String playerName = extractPlayerName(lowerInput);
        BuildType buildType = extractBuildType(lowerInput);

        return new ParseResult(playerName, buildType);
    }
    
    // Extract the player's name from the input
    private static String extractPlayerName(String input) {
        for (Pattern pattern : NAME_PATTERNS) {
            Matcher matcher = pattern.matcher(input);
            if (matcher.find()) {
                String name = matcher.group(1).trim();
                
                // Validate name is not empty after trimming
                if (name.isEmpty()) {
                    continue;
                }
                
                // Capitalize each word in the name (handles multi-word names)
                String[] words = name.split("\\s+");
                StringBuilder capitalizedName = new StringBuilder();
                
                for (String word : words) {
                    if (!word.isEmpty()) {
                        if (!capitalizedName.isEmpty()) {
                            capitalizedName.append(" ");
                        }
                        // Capitalize first letter, lowercase the rest
                        capitalizedName.append(word.substring(0, 1).toUpperCase());
                        if (word.length() > 1) {
                            capitalizedName.append(word.substring(1).toLowerCase());
                        }
                    }
                }
                
                return capitalizedName.toString();
            }
        }
        return null;
    }

    // Extract the build type from the input
    private static BuildType extractBuildType(String lowerInput) {
        for (Pattern pattern : BUILD_TYPE_PATTERNS) {
            Matcher matcher = pattern.matcher(lowerInput);
            if (matcher.find()) {
                return BuildType.valueOf(matcher.group(1).toUpperCase());
            }
        }
        return null;
    }
    
    /**
     * Parse input specifically for just a name (step 1 of initialization)
     * More lenient than the full parse - accepts simple name inputs
     * 
     * @param input User's input
     * @return The extracted player name, or null if not found
     */
    public static String parseNameOnly(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }
        
        String trimmed = input.trim();
        String lowerInput = trimmed.toLowerCase();
        
        // First try the structured patterns
        String structuredName = extractPlayerName(lowerInput);
        if (structuredName != null) {
            return structuredName;
        }
        
        // If no build type keyword is present, treat the whole input as a name
        // (for simple inputs like just "Hero" or "John Smith")
        if (extractBuildType(lowerInput) == null) {
            Matcher simpleMatcher = SIMPLE_NAME_PATTERN.matcher(trimmed);
            if (simpleMatcher.matches()) {
                // Capitalize the name properly
                return capitalizeName(simpleMatcher.group(1).trim());
            }
        }
        
        return null;
    }
    
    /**
     * Parse input specifically for just a build type (step 2 of initialization)
     * 
     * @param input User's input
     * @return The extracted build type, or null if not found
     */
    public static BuildType parseBuildOnly(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }
        return extractBuildType(input.toLowerCase().trim());
    }
    
    /**
     * Helper method to capitalize a name properly
     */
    private static String capitalizeName(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        
        String[] words = name.split("\\s+");
        StringBuilder capitalizedName = new StringBuilder();
        
        for (String word : words) {
            if (!word.isEmpty()) {
                if (!capitalizedName.isEmpty()) {
                    capitalizedName.append(" ");
                }
                capitalizedName.append(word.substring(0, 1).toUpperCase());
                if (word.length() > 1) {
                    capitalizedName.append(word.substring(1).toLowerCase());
                }
            }
        }
        
        return capitalizedName.toString();
    }
}
