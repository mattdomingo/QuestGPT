package com.questgpt.backend.dto;

import java.util.List;

/**
 * DTO representing what the frontend receives after any game action
 * Includes only the information needed for the frontend to render the current session state
 * Lightweight view of the GameSession entity
 */
public class SessionView{

    //session id
    private String sessionToken;

    //current phase
    private String phase;

    //player info
    private String playerName;
    private String buildType;
    private int currentHp;
    private int maxHp;
    private int damage;
    private int currentStamina;
    private int maxStamina;
    private int level;
    private int coins;
    private int enemiesDefeated;

    //enemy info (null if not in FIGHT phase)
    private String enemyName;
    private Integer enemyHp;
    private Integer enemyDamage;
    private Integer enemyStamina;

    //npc info (null if not in SHOP phase)
    private String npcName;
    private String npcDescription;

    //item lists
    private List<ItemView> inventory;
    private List<ItemView> storeItems;

    //message log/prompt history
    private List<String> messages;

    //constructors
    public SessionView() {}

    public static class ItemView {
        private Long id;
        private String name;
        private String kind; //WEAPON, ARMOR, POTION, etc.
        private int price;
        private String description;
        private int quantity;
    

        //constructors
        public ItemView() {}

        public ItemView(Long id, String name, String kind, int price, String description, int quantity) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.price = price;
            this.description = description;
            this.quantity = quantity;
        }

        //getters and setters
        public Long getId() {
            return id;
        }
        public void setId(Long id) {
            this.id = id;
        }
        public String getName() {
            return name;
        }   
        public void setName(String name) {
            this.name = name;
        }
        public String getKind() {
            return kind;
        }
        public void setKind(String kind) {
            this.kind = kind;
        }
        public int getPrice() {
            return price;
        }
        public void setPrice(int price) {
            this.price = price;
        }
        public String getDescription() {
            return description; 
        }
        public void setDescription(String description) {
            this.description = description;
        }
        public int getQuantity() {
            return quantity;
        }
        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

    }

    //getters and setters
    public String getSessionToken() {
        return sessionToken;
    }
    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    public String getPhase() {
        return phase;
    }
    public void setPhase(String phase) {
        this.phase = phase;
    }

    public String getPlayerName() {
        return playerName;
    }
    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public String getBuildType() {
        return buildType;
    }
    public void setBuildType(String buildType) {
        this.buildType = buildType;
    }

    public int getCurrentHp() {
        return currentHp;
    }
    public void setCurrentHp(int currentHp) {
        this.currentHp = currentHp;
    }

    public int getMaxHp() {
        return maxHp;
    }
    public void setMaxHp(int maxHp) {
        this.maxHp = maxHp;
    }

    public int getDamage() {
        return damage;
    }
    public void setDamage(int damage) {
        this.damage = damage;
    }

    public int getCurrentStamina() {
        return currentStamina;
    }
    public void setCurrentStamina(int currentStamina) {
        this.currentStamina = currentStamina;
    }

    public int getMaxStamina() {
        return maxStamina;
    }
    public void setMaxStamina(int maxStamina) {
        this.maxStamina = maxStamina;
    }

    public int getLevel() {
        return level;
    }
    public void setLevel(int level) {
        this.level = level;
    }

    public int getCoins() {
        return coins;
    }
    public void setCoins(int coins) {
        this.coins = coins;
    }

    public int getEnemiesDefeated() {
        return enemiesDefeated;
    }
    public void setEnemiesDefeated(int enemiesDefeated) {
        this.enemiesDefeated = enemiesDefeated;
    }

    public String getEnemyName() {
        return enemyName;
    }
    public void setEnemyName(String enemyName) {
        this.enemyName = enemyName;
    }

    public Integer getEnemyHp() {
        return enemyHp;
    }
    public void setEnemyHp(Integer enemyHp) {
        this.enemyHp = enemyHp;
    }

    public Integer getEnemyDamage() {
        return enemyDamage;
    }
    public void setEnemyDamage(Integer enemyDamage) {
        this.enemyDamage = enemyDamage;
    }

    public Integer getEnemyStamina() {
        return enemyStamina;
    }
    public void setEnemyStamina(Integer enemyStamina) {
        this.enemyStamina = enemyStamina;
    }

    public String getNpcName() {
        return npcName;
    }
    public void setNpcName(String npcName) {
        this.npcName = npcName;
    }

    public String getNpcDescription() {
        return npcDescription;
    }
    public void setNpcDescription(String npcDescription) {
        this.npcDescription = npcDescription;
    }

    public List<ItemView> getInventory() {
        return inventory;
    }
    public void setInventory(List<ItemView> inventory) {
        this.inventory = inventory;
    }

    public List<ItemView> getStoreItems() {
        return storeItems;
    }
    public void setStoreItems(List<ItemView> storeItems) {
        this.storeItems = storeItems;
    }

    public List<String> getMessages() {
        return messages;
    }
    public void setMessages(List<String> messages) {
        this.messages = messages;
    }
    
}