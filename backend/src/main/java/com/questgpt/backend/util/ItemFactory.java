package com.questgpt.backend.util;

import com.questgpt.backend.entity.GameSession.BuildType;

public class ItemFactory {

    public enum ItemType {
        WEAPON,
        ARMOR,
        GEM
    }

    public static class ItemAttributes {
        private final String name;
        private final String description;
        private final int damageBonus;
        private final int hpBonus;
        private final int speedBonus;
        private final int staminaBonus;
        private final int cost;

        public ItemAttributes(String name, String description, int damageBonus, int hpBonus, int speedBonus, int staminaBonus, int cost) {
            this.name = name;
            this.description = description;
            this.damageBonus = damageBonus;
            this.hpBonus = hpBonus;
            this.speedBonus = speedBonus;
            this.staminaBonus = staminaBonus;
            this.cost = cost;
        }

        public String getName() { return name; }
        public String getDescription() { return description; }
        public int getDamageBonus() { return damageBonus; }
        public int getHpBonus() { return hpBonus; }
        public int getSpeedBonus() { return speedBonus; }
        public int getStaminaBonus() { return staminaBonus; }
        public int getCost() { return cost; }
    }

    public static ItemAttributes getItemAttributes(BuildType build, ItemType type, int level) {
        int cost = calculateCost(level);
        
        switch (type) {
            case WEAPON:
                return createWeapon(build, level, cost);
            case ARMOR:
                return createArmor(build, level, cost);
            case GEM:
                return createGem(build, level, cost);
            default:
                throw new IllegalArgumentException("Unknown item type: " + type);
        }
    }
    
    private static int calculateCost(int level) {
        return 10 * level + (level * level * 5);
    }

    private static ItemAttributes createWeapon(BuildType build, int level, int cost) {
        String name;
        String desc;
        int dmg = 0;
        
        // Base damage per level varies by build
        switch (build) {
            case HEAVY:
                name = "Heavy War Hammer " + toRoman(level);
                desc = "A massive hammer that crushes enemies.";
                dmg = 5 + (level * 4);
                break;
            case LIGHT:
                name = "Swift Dagger " + toRoman(level);
                desc = "A lightweight dagger for quick strikes.";
                dmg = 3 + (level * 2);
                break;
            case BALANCED:
            default:
                name = "Iron Longsword " + toRoman(level);
                desc = "A reliable sword for any situation.";
                dmg = 4 + (level * 3);
                break;
        }
        
        return new ItemAttributes(name, desc, dmg, 0, 0, 0, cost);
    }

    private static ItemAttributes createArmor(BuildType build, int level, int cost) {
        String name;
        String desc;
        int hp = 0;
        
        switch (build) {
            case HEAVY:
                name = "Plate Armor " + toRoman(level);
                desc = "Thick plating that absorbs heavy blows.";
                hp = 20 + (level * 15);
                break;
            case LIGHT:
                name = "Leather Tunic " + toRoman(level);
                desc = "Lightweight armor that allows freedom of movement.";
                hp = 10 + (level * 8);
                break;
            case BALANCED:
            default:
                name = "Chainmail " + toRoman(level);
                desc = "Interlinked rings providing balanced protection.";
                hp = 15 + (level * 10);
                break;
        }
        
        return new ItemAttributes(name, desc, 0, hp, 0, 0, cost);
    }

    private static ItemAttributes createGem(BuildType build, int level, int cost) {
        String name;
        String desc;
        int speed = 0;
        int stamina = 0;
        
        switch (build) {
            case HEAVY:
                name = "Ruby of Strength " + toRoman(level);
                desc = "A gem that pulses with raw power.";
                // Heavy doesn't focus on speed, maybe some stamina
                speed = level; 
                stamina = level * 5;
                break;
            case LIGHT:
                name = "Sapphire of Speed " + toRoman(level);
                desc = "A gem that makes you feel lighter than air.";
                speed = 3 + (level * 3);
                stamina = level * 5;
                break;
            case BALANCED:
            default:
                name = "Emerald of Vitality " + toRoman(level);
                desc = "A gem that enhances your endurance.";
                speed = 2 + (level * 2);
                stamina = level * 5;
                break;
        }
        
        return new ItemAttributes(name, desc, 0, 0, speed, stamina, cost);
    }

    private static String toRoman(int number) {
        if (number <= 0) return "";
        if (number >= 10) return "X" + toRoman(number - 10);
        if (number >= 9) return "IX" + toRoman(number - 9);
        if (number >= 5) return "V" + toRoman(number - 5);
        if (number >= 4) return "IV" + toRoman(number - 4);
        return "I" + toRoman(number - 1);
    }
}

