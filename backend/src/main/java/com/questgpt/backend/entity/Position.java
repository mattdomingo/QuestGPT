package com.questgpt.backend.entity;

/**
 * Enum representing combat positions in the arena
 * Used for directional combat mechanics where both player and enemy
 * occupy one of three positions: LEFT, CENTER, or RIGHT
 */
public enum Position {
    LEFT,
    CENTER,
    RIGHT;
    
    /**
     * Get a random position (for enemy AI)
     */
    public static Position random() {
        Position[] values = values();
        return values[(int) (Math.random() * values.length)];
    }
}