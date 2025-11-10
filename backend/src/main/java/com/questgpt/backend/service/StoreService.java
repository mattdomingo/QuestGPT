package com.questgpt.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.dto.StoreCommand;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ItemStats;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import com.questgpt.backend.repository.ItemStatsRepository;
import com.questgpt.backend.repository.ShopEventRepository;
import com.questgpt.backend.util.Mappers;
import com.questgpt.backend.util.NpcNameGenerator;

//TODO: Implement store items in sessionview on store command

/**
 * StoreService.java
 * 
 * Service layer for handling shop/store workflows
 * Manages store inventory generation, buying, and selling items
 * Integrates with LLM service to generate dynamic NPC descriptions
 */
@Service
public class StoreService {
    
    private final GameSessionRepository sessionRepo;
    private final ItemStatsRepository itemStatsRepo;
    private final ItemRepository itemRepo;
    private final ShopEventRepository shopRepo;
    private final LlmService llmService;
    
    public StoreService(GameSessionRepository sessionRepo,
                       ItemStatsRepository itemStatsRepo,
                       ItemRepository itemRepo,
                       ShopEventRepository shopRepo,
                       LlmService llmService) {
        this.sessionRepo = sessionRepo;
        this.itemStatsRepo = itemStatsRepo;
        this.itemRepo = itemRepo;
        this.shopRepo = shopRepo;
        this.llmService = llmService;
    }
    
    /**
     * Handle a store action command from the player
     * 
     * @param token Session token for authentication
     * @param command Store command (LIST, INVENTORY, BUY, SELL, DONE)
     * @return SessionView with updated game state and store inventory
     */
    @Transactional
    public SessionView handleStoreAction(String token, StoreCommand command) {
        // 1. Validate session and get GameSession
        // Find session by token, throw exception if not found
        Optional<GameSession> sessionOpt = sessionRepo.findBySessionToken(token);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        GameSession session = sessionOpt.get();
        
        // 2. Create new ShopEvent for each shop visit
        // Generate unique NPC with random name and LLM-generated description
        String shopType = "General"; // Default shop type
        String npcName = NpcNameGenerator.getRandomName();
        String npcDescription = llmService.generateNpcDescription(shopType, session.getLevel());
        
        ShopEvent currentShop = new ShopEvent(session, npcName, npcDescription, shopType);
        currentShop = shopRepo.save(currentShop);
        
        // 3. Process action based on command type
        List<String> messages = new ArrayList<>();
        List<SessionView.ItemView> storeItems = new ArrayList<>();
        
        switch (command.getAction()) {
            case LIST:
                // Show available items in store
                List<ItemStats> availableItems = generateStoreInventory(session.getLevel());
                storeItems = availableItems.stream()
                    .map(Mappers::fromItemStatsEntity)
                    .collect(Collectors.toList());
                messages.add("Welcome to the shop! Here are items available for purchase:");
                break;
                
            case INVENTORY:
                // Show player's current inventory
                messages.add("Here is your current inventory:");
                break;
                
            case BUY:
                // Purchase an item
                if (command.getItemId() == null) {
                    messages.add("Error: No item ID provided");
                } else {
                    try {
                        Item purchasedItem = buyItem(session, command.getItemId(), currentShop);
                        messages.add("Successfully purchased: " + purchasedItem.getItemStats().getItemName());
                    } catch (IllegalArgumentException e) {
                        messages.add("Error: " + e.getMessage());
                    }
                }
                break;
                
            case SELL:
                // Sell an item from inventory
                if (command.getItemId() == null) {
                    messages.add("Error: No item ID provided");
                } else {
                    try {
                        sellItem(session, command.getItemId());
                        messages.add("Item sold successfully");
                    } catch (IllegalArgumentException e) {
                        messages.add("Error: " + e.getMessage());
                    }
                }
                break;
                
            case DONE:
                // Exit shop and transition to next phase
                messages.add("Thank you for visiting! Good luck on your journey.");
                session.setCurrentPhase(GameSession.GamePhase.STORY);
                sessionRepo.save(session);
                break;
        }
        
        // 4. Get player's current inventory
        List<Item> playerInventory = itemRepo.findByGameSession(session);
        
        // 5. Return SessionView with store items, messages, and NPC info (no enemy in shop)
        return Mappers.toSessionView(session, messages, playerInventory, storeItems, null, currentShop);
    }
    
    /**
     * Generate store inventory items based on player level
     * Items are generated dynamically, not stored in DB until purchased
     * 
     * @param playerLevel The player's current level
     * @return List of ItemStats templates available for purchase
     */
    public List<ItemStats> generateStoreInventory(int playerLevel) {
        // Generate 3 simple stub items based on player level
        // These are temporary objects NOT saved to the database
        List<ItemStats> storeItems = new ArrayList<>();
        String levelPrefix = "Level " + playerLevel + " ";
        
        // Item 1: Weapon (damage boost)
        ItemStats weapon = new ItemStats();
        weapon.setItemName(levelPrefix + "Sword");
        weapon.setItemType("WEAPON");
        weapon.setDescription("A sharp blade suitable for adventurers of level " + playerLevel);
        weapon.setDamageBonus(playerLevel * 2);
        weapon.setDefenseBonus(0);
        weapon.setSpeedBonus(0);
        weapon.setHpBonus(0);
        weapon.setBaseCost(playerLevel * 10);
        weapon.setLevelGenerated(playerLevel);
        storeItems.add(weapon);
        
        // Item 2: Armor (defense/HP boost)
        ItemStats armor = new ItemStats();
        armor.setItemName(levelPrefix + "Armor");
        armor.setItemType("ARMOR");
        armor.setDescription("Protective gear for level " + playerLevel + " warriors");
        armor.setDamageBonus(0);
        armor.setDefenseBonus(playerLevel * 2);
        armor.setSpeedBonus(0);
        armor.setHpBonus(playerLevel * 5);
        armor.setBaseCost(playerLevel * 12);
        armor.setLevelGenerated(playerLevel);
        storeItems.add(armor);
        
        // Item 3: Boots (speed boost)
        ItemStats boots = new ItemStats();
        boots.setItemName(levelPrefix + "Boots");
        boots.setItemType("ACCESSORY");
        boots.setDescription("Swift boots that increase your speed at level " + playerLevel);
        boots.setDamageBonus(0);
        boots.setDefenseBonus(0);
        boots.setSpeedBonus(playerLevel * 1);
        boots.setHpBonus(0);
        boots.setBaseCost(playerLevel * 8);
        boots.setLevelGenerated(playerLevel);
        storeItems.add(boots);
        
        return storeItems;
    }
    
    /**
     * Purchase an item from the store
     * 
     * @param session The game session
     * @param itemStatsId ID of the ItemStats template to buy
     * @param currentShop Current shop event (for tracking purchases)
     * @return Created Item entity added to player's inventory
     */
    @Transactional
    public Item buyItem(GameSession session, Long itemStatsId, ShopEvent currentShop) {
        // 1. Get ItemStats by ID
        // This is the template/blueprint for the item
        Optional<ItemStats> statsOpt = itemStatsRepo.findById(itemStatsId);
        if (statsOpt.isEmpty()) {
            throw new IllegalArgumentException("Item not found");
        }
        ItemStats stats = statsOpt.get();
        
        // 2. Check if player has enough coins
        // Compare player's coins to item's base cost
        if (session.getCoins() < stats.getBaseCost()) {
            throw new IllegalArgumentException("Not enough coins. Need " + stats.getBaseCost() + " but have " + session.getCoins());
        }
        
        // 3. Create Item instance linked to session and ItemStats
        // This creates a new owned item in player's inventory
        Item newItem = new Item(session, stats, stats.getBaseCost());
        newItem.setShopEvent(currentShop);
        newItem = itemRepo.save(newItem);
        
        // 4. Deduct coins from session
        // Subtract the cost from player's total coins
        session.setCoins(session.getCoins() - stats.getBaseCost());
        
        // 5. Update ShopEvent coins_spent
        // Track total amount spent in this shop visit
        currentShop.setCoinsSpent(currentShop.getCoinsSpent() + stats.getBaseCost());
        shopRepo.save(currentShop);
        sessionRepo.save(session);
        
        // 6. Return the newly purchased item
        return newItem;
    }
    
    /**
     * Sell an item from player's inventory
     * 
     * @param session The game session
     * @param itemId ID of the Item to sell
     */
    @Transactional
    public void sellItem(GameSession session, Long itemId) {
        // 1. Get Item by ID and verify ownership
        // Ensure the item exists and belongs to this player
        Optional<Item> itemOpt = itemRepo.findById(itemId);
        if (itemOpt.isEmpty()) {
            throw new IllegalArgumentException("Item not found");
        }
        Item item = itemOpt.get();
        
        // Verify the item belongs to this session
        if (!item.getGameSession().getId().equals(session.getId())) {
            throw new IllegalArgumentException("Item does not belong to this player");
        }
        
        // 2. Calculate sell price (typically half of purchase price)
        // Players get back 50% of what they paid
        int sellPrice = item.getPricePaid() / 2;
        
        // 3. Add coins to session
        // Give player the sell price
        session.setCoins(session.getCoins() + sellPrice);
        sessionRepo.save(session);
        
        // 4. Delete Item from inventory
        // Remove the item permanently from database
        itemRepo.delete(item);
    }
}

