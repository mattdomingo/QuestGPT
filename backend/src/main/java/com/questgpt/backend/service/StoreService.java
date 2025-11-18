package com.questgpt.backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
    private final StoryService storyService;
    
    public StoreService(GameSessionRepository sessionRepo,
                       ItemStatsRepository itemStatsRepo,
                       ItemRepository itemRepo,
                       ShopEventRepository shopRepo,
                       LlmService llmService,
                       StoryService storyService) {
        this.sessionRepo = sessionRepo;
        this.itemStatsRepo = itemStatsRepo;
        this.itemRepo = itemRepo;
        this.shopRepo = shopRepo;
        this.llmService = llmService;
        this.storyService = storyService;
    }
    
    /**
     * Handle a store action command from the player
     * 
     * @param token Session token for authentication
     * @param command Store command (BUY, SELL, DONE) or null for simple viewing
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
        
        // 2. Create NEW shop event if entering from another phase
        // This gives fresh items and a new NPC each time player enters shop
        boolean alreadyInShop = session.getCurrentPhase() == GameSession.GamePhase.SHOP;
        ShopEvent currentShop;
        if (alreadyInShop) {
            List<ShopEvent> recentShops = shopRepo.findByGameSessionOrderByVisitTimeDesc(session);
            if (!recentShops.isEmpty()) {
                currentShop = recentShops.get(0);
            } else {
                currentShop = startNewShopVisit(session);
            }
        } else {
            currentShop = startNewShopVisit(session);
        }
        
        // Set phase to SHOP
        session.setCurrentPhase(GameSession.GamePhase.SHOP);
        sessionRepo.save(session);
        
        // 3. Generate full store inventory and get purchased slot indices
        List<ItemStats> fullInventory = generateStoreInventory(session.getLevel());
        Set<Integer> shopPurchasedIndices = currentShop.getPurchasedItemIndices();
        if (shopPurchasedIndices == null) {
            shopPurchasedIndices = new HashSet<>();
            currentShop.setPurchasedItemIndices(shopPurchasedIndices);
        }
        Set<Integer> purchasedIndices = new HashSet<>(shopPurchasedIndices);
        
        // 5. Filter out purchased items and convert to ItemView
        // Use original index as ID so frontend knows which index to buy
        List<SessionView.ItemView> storeItems = new ArrayList<>();
        for (int i = 0; i < fullInventory.size(); i++) {
            if (!purchasedIndices.contains(i)) {
                ItemStats stats = fullInventory.get(i);
                // Use index as ID for store items so frontend can reference the correct item
                SessionView.ItemView itemView = new SessionView.ItemView(
                    (long) i,  // Use original index as ID
                    stats.getItemName(),
                    stats.getItemType(),
                    stats.getBaseCost(),
                    stats.getDescription(),
                    1
                );
                storeItems.add(itemView);
            }
        }
        
        // 7. Process action based on command type
        List<String> messages = new ArrayList<>();
        if (!alreadyInShop) {
            messages.add("You enter the shop and are greeted by " + currentShop.getNpcName() + ".");
            messages.add(currentShop.getNpcDescription());
        }
        
        StoreCommand.StoreAction action = (command != null) ? command.getAction() : null;

        if (action == null) {
            if (alreadyInShop) {
                messages.add(currentShop.getNpcName() + " shows you what's still for sale.");
            }
        } else {
            switch (action) {
                //TODO: Implement inventory maximum limit
                //Prob just be access the current sessionview.inventory.size() and compare to the max inventory size
                case BUY:
                    // Purchase an item by index (0, 1, 2)
                    if (command.getItemId() == null) {
                        messages.add("Error: No item index provided. Use 'buy item 0', 'buy item 1', or 'buy item 2'.");
                    } else {
                        try {
                            int itemIndex = command.getItemId().intValue();
                            
                            // Check if item was already purchased
                            if (purchasedIndices.contains(itemIndex)) {
                                messages.add("Error: This item has already been purchased.");
                            } else {
                                Item purchasedItem = buyItemByIndex(session, itemIndex, currentShop);
                                messages.add("Successfully purchased: " + purchasedItem.getItemStats().getItemName());
                                shopPurchasedIndices.add(itemIndex);
                                
                                // Remove purchased item from storeItems display using the index as ID
                                storeItems = storeItems.stream()
                                    .filter(item -> !item.getId().equals((long) itemIndex))
                                    .collect(Collectors.toList());
                            }
                        } catch (IllegalArgumentException e) {
                            messages.add("Error: " + e.getMessage());
                        } catch (Exception e) {
                            messages.add("Error: Invalid item index. Use 0, 1, or 2.");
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
                    session.setCurrentPhase(GameSession.GamePhase.STORY);
                    sessionRepo.save(session);
                    return storyService.handleStoryPhase(token, "");
                    
                default:
                    // Invalid command - store state doesn't change
                    messages.add("Invalid command. Use 'buy item [0-2]', 'sell item [id]', or 'done'.");
                    break;
            }
        }
        
        // 8. Get player's current inventory
        List<Item> playerInventory = itemRepo.findByGameSession(session);
        
        // 9. Return SessionView with persistent store items, messages, and NPC info
        return Mappers.toSessionView(session, messages, playerInventory, storeItems, null, currentShop);
    }
    
    /**
     * Create a new ShopEvent with fresh NPC and description
     * Every shop action creates a brand new shop with fresh items
     */
    public ShopEvent startNewShopVisit(GameSession session) {
        String shopType = "General";
        String npcName = NpcNameGenerator.getRandomName();
        String npcDescription = llmService.generateNpcDescription(shopType, session.getLevel());
        
        ShopEvent newShop = new ShopEvent(session, npcName, npcDescription, shopType);
        return shopRepo.save(newShop);
    }
    
    /**
     * TODO: Implement dictionary of names and descriptions to be randomly selected
     * TODO: show item id that the user types to buy
     * Generate store inventory items based on player level
     * Items are generated in-memory and only saved to DB on actual purchase
     * 
     * @param playerLevel The player's current level
     * @return List of ItemStats templates available for purchase (no IDs yet)
     */
    public List<ItemStats> generateStoreInventory(int playerLevel) {
        // Generate 3 simple stub items based on player level
        // These are kept in memory and only saved to DB on purchase
        List<ItemStats> storeItems = new ArrayList<>();
        String levelPrefix = "Level " + playerLevel + " ";
        
        // Item 1: Weapon (damage boost)
        ItemStats weapon = new ItemStats();
        weapon.setItemName(levelPrefix + "Sword of Strength");
        weapon.setItemType("WEAPON");
        weapon.setDescription("A sharp blade suitable for adventurers of level " + playerLevel);
        weapon.setDamageBonus(playerLevel * 2);
        weapon.setSpeedBonus(0);
        weapon.setHpBonus(0);
        weapon.setStaminaBonus(0);
        weapon.setBaseCost(playerLevel * 5);
        weapon.setLevelGenerated(playerLevel);
        storeItems.add(weapon);
        
        // Item 2: Armor (HP boost)
        ItemStats armor = new ItemStats();
        armor.setItemName(levelPrefix + "Armor of Protection");
        armor.setItemType("ARMOR");
        armor.setDescription("Protective gear for level " + playerLevel + " warriors");
        armor.setDamageBonus(0);
        armor.setSpeedBonus(0);
        armor.setHpBonus(playerLevel * 5);
        armor.setStaminaBonus(0);
        armor.setBaseCost(playerLevel * 5);
        armor.setLevelGenerated(playerLevel);
        storeItems.add(armor);
        
        // Item 3: gem (speed/stamina boost)
        ItemStats gem = new ItemStats();
        gem.setItemName(levelPrefix + "Royal Gemstone");
        gem.setItemType("GEM");
        gem.setDescription("Gemstone of royal blood that increases your speed and stamina at level " + playerLevel);
        gem.setDamageBonus(0);
        gem.setSpeedBonus(playerLevel * 1);
        gem.setHpBonus(0);
        gem.setStaminaBonus(playerLevel * 3);
        gem.setBaseCost(playerLevel * 10);
        gem.setLevelGenerated(playerLevel);
        storeItems.add(gem);
        
        return storeItems;
    }
    
    /**
     * Purchase an item from the store by index
     * 
     * @param session The game session
     * @param itemIndex Index of the item in the store inventory (0, 1, or 2)
     * @param currentShop Current shop event (for tracking purchases)
     * @return Created Item entity added to player's inventory
     */
    @Transactional
    public Item buyItemByIndex(GameSession session, int itemIndex, ShopEvent currentShop) {
        // 1. Generate store inventory to get available items
        List<ItemStats> availableItems = generateStoreInventory(session.getLevel());
        
        // 2. Validate index
        if (itemIndex < 0 || itemIndex >= availableItems.size()) {
            throw new IllegalArgumentException("Invalid item index. Choose 0, 1, or 2.");
        }
        
        // 3. Get the ItemStats at the specified index
        ItemStats stats = availableItems.get(itemIndex);
        
        // 4. Check if player has enough coins
        if (session.getCoins() < stats.getBaseCost()) {
            throw new IllegalArgumentException("Not enough coins. Need " + stats.getBaseCost() + " but have " + session.getCoins());
        }
        
        // 5. Save ItemStats to DB (only on purchase)
        stats = itemStatsRepo.save(stats);
        
        // 6. Create Item instance linked to session and ItemStats
        Item newItem = new Item(session, stats, stats.getBaseCost());
        newItem.setShopEvent(currentShop);
        newItem = itemRepo.save(newItem);
        
        // 7. Deduct coins from session
        session.setCoins(session.getCoins() - stats.getBaseCost());
        
        // 8. Update ShopEvent coins_spent
        currentShop.setCoinsSpent(currentShop.getCoinsSpent() + stats.getBaseCost());
        shopRepo.save(currentShop);
        sessionRepo.save(session);
        
        // 9. Return the newly purchased item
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
        // Remove the item permanently from database and delete its stats record
        itemRepo.delete(item);
        itemStatsRepo.delete(item.getItemStats());
    }
}

