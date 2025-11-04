/**
 * StoreService.java
 * 
 * Service layer for handling shop/store actions.
 * Manages shop visits, inventory generation, item purchases, and shop event recording.
 * 
 * Primary Purpose:
 * - Process shop actions from player input
 * - Create or retrieve shop events (tracks NPC shopkeeper details)
 * - Generate store inventory from ItemStats templates
 * - Handle item purchases (buy only for now)
 * - Update player coins and inventory
 * - Return updated game state as SessionView
 * 
 * Current Implementation:
 * - Stub/framework for future shop system
 * - Basic purchase functionality placeholder
 * - Proper data flow structure for expansion
 */

package com.questgpt.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ItemStats;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import com.questgpt.backend.repository.ItemStatsRepository;
import com.questgpt.backend.repository.ShopEventRepository;
import com.questgpt.backend.util.Mappers;

@Service
public class StoreService {
    
    private static final Logger logger = LoggerFactory.getLogger(StoreService.class);
    
    private final GameSessionRepository sessionRepository;
    private final ShopEventRepository shopEventRepository;
    private final ItemStatsRepository itemStatsRepository;
    private final ItemRepository itemRepository;
    
    public StoreService(GameSessionRepository sessionRepository,
                       ShopEventRepository shopEventRepository,
                       ItemStatsRepository itemStatsRepository,
                       ItemRepository itemRepository) {
        this.sessionRepository = sessionRepository;
        this.shopEventRepository = shopEventRepository;
        this.itemStatsRepository = itemStatsRepository;
        this.itemRepository = itemRepository;
    }
    
    /**
     * Handle store action from player
     * 
     * @param sessionToken Player's session token
     * @param command Original user command (for future purchase parsing)
     * @return SessionView with updated shop state
     */
    @Transactional
    public SessionView handleStoreAction(String sessionToken, String command) {
        logger.info("Processing store action for session: {}", sessionToken);
        
        // Load game session
        Optional<GameSession> sessionOpt = sessionRepository.findBySessionToken(sessionToken);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid session token");
        }
        
        GameSession session = sessionOpt.get();
        
        // Get or create shop event
        ShopEvent shopEvent = getOrCreateShopEvent(session);
        logger.debug("Using shop event: {} (NPC: {})", shopEvent.getId(), shopEvent.getNpcName());
        
        // Generate store inventory
        List<SessionView.ItemView> storeInventory = generateStoreInventory(session);
        
        // Process purchase if command indicates buying (STUB - to be expanded)
        List<String> messages = new ArrayList<>();
        if (command != null && command.toLowerCase().contains("buy")) {
            // TODO: Shop engineer should expand this with item name parsing, purchase logic
            messages.add(String.format("Welcome to %s's shop! (Purchase system pending implementation)", shopEvent.getNpcName()));
        } else {
            messages.add(String.format("You enter %s's shop. %s greets you warmly. What would you like to buy?", 
                shopEvent.getNpcName(), shopEvent.getNpcName()));
        }
        
        // Update session phase to SHOP
        session.setCurrentPhase(GameSession.GamePhase.SHOP);
        sessionRepository.save(session);
        
        // Load player inventory
        List<Item> playerInventory = itemRepository.findByGameSession(session);
        
        // Convert to SessionView (no enemy in shop phase)
        return Mappers.toSessionView(session, messages, playerInventory, storeInventory, null);
    }
    
    /**
     * Get existing shop event for current phase or create new one
     */
    private ShopEvent getOrCreateShopEvent(GameSession session) {
        // Try to find existing shop event for this session at current level
        List<ShopEvent> existingShops = shopEventRepository.findByGameSessionOrderByVisitTimeDesc(session);
        
        if (!existingShops.isEmpty()) {
            // Return most recent shop event
            return existingShops.get(0);
        }
        
        // Create new shop event (STUB - to be expanded with LLM generation)
        ShopEvent newShop = generateShopEvent(session);
        return shopEventRepository.save(newShop);
    }
    
    /**
     * Generate shop event with NPC details (STUB implementation)
     * TODO: Shop engineer should expand this with LLM generation
     */
    private ShopEvent generateShopEvent(GameSession session) {
        ShopEvent shop = new ShopEvent();
        shop.setGameSession(session);
        shop.setNpcName("Merchant Grimbold");
        shop.setNpcDescription("A weathered merchant with keen eyes");
        shop.setNpcAppearance("An old dwarf with a long gray beard");
        shop.setNpcPersonality("Gruff but fair");
        shop.setShopType("General Store");
        shop.setCoinsSpent(0);
        
        logger.info("Created new shop event for session {}", session.getSessionToken());
        return shop;
    }
    
    /**
     * Generate store inventory from ItemStats templates (STUB implementation)
     * TODO: Shop engineer should expand this with:
     * - Level-appropriate item filtering
     * - LLM-generated items
     * - Dynamic pricing
     * - Limited stock
     */
    private List<SessionView.ItemView> generateStoreInventory(GameSession session) {
        // Get all item templates (or filter by level in future)
        List<ItemStats> allItems = itemStatsRepository.findAll();
        
        // Convert to ItemView DTOs for store display
        List<SessionView.ItemView> storeItems = allItems.stream()
            .limit(5) // Limit to 5 items for now
            .map(Mappers::fromItemStatsEntity)
            .collect(Collectors.toList());
        
        // If no items exist, create some basic ones (STUB)
        if (storeItems.isEmpty()) {
            storeItems = createBasicStoreInventory();
        }
        
        return storeItems;
    }
    
    /**
     * Create basic store inventory if none exists (STUB)
     */
    private List<SessionView.ItemView> createBasicStoreInventory() {
        List<SessionView.ItemView> items = new ArrayList<>();
        
        // Create some basic items for testing
        items.add(Mappers.toItemView(null, "Health Potion", "CONSUMABLE", 20, "Restores 30 HP", 1));
        items.add(Mappers.toItemView(null, "Iron Sword", "WEAPON", 50, "A sturdy blade (+5 damage)", 1));
        items.add(Mappers.toItemView(null, "Leather Armor", "ARMOR", 40, "Basic protection (+3 defense)", 1));
        
        return items;
    }
    
    /**
     * Purchase an item from the store (STUB implementation)
     * TODO: Shop engineer should expand with LLM integration and advanced features
     * 
     * @param session The game session
     * @param itemStatsId The ID of the ItemStats template to purchase
     * @param shopEvent The shop event where purchase is happening
     * @return Purchased Item entity
     */
    @Transactional
    public Item buyItem(GameSession session, Long itemStatsId, ShopEvent shopEvent) {
        // 1. Load item stats template
        Optional<ItemStats> itemStatsOpt = itemStatsRepository.findById(itemStatsId);
        if (itemStatsOpt.isEmpty()) {
            throw new IllegalArgumentException("Item not found");
        }
        
        ItemStats itemStats = itemStatsOpt.get();
        int cost = itemStats.getBaseCost();
        
        // 2. Check if player has enough coins
        if (session.getCoins() < cost) {
            throw new IllegalArgumentException("Not enough coins to purchase this item");
        }
        
        // 3. Deduct coins from player
        session.setCoins(session.getCoins() - cost);
        sessionRepository.save(session);
        
        // 4. Create and save item instance linked to player
        Item item = new Item();
        item.setGameSession(session);
        item.setItemStats(itemStats);
        item.setPricePaid(cost);
        item = itemRepository.save(item);
        
        // 5. Update shop event coins spent
        if (shopEvent != null) {
            shopEvent.setCoinsSpent(shopEvent.getCoinsSpent() + cost);
            shopEventRepository.save(shopEvent);
        }
        
        logger.info("Player {} purchased {} for {} coins", 
            session.getPlayerName(), itemStats.getItemName(), cost);
        
        return item;
    }
    
    /**
     * Sell an item from inventory (STUB implementation)
     * TODO: Shop engineer should expand with dynamic pricing
     * 
     * @param session The game session
     * @param itemId The ID of the Item to sell
     */
    @Transactional
    public void sellItem(GameSession session, Long itemId) {
        // 1. Load item from inventory
        Optional<Item> itemOpt = itemRepository.findById(itemId);
        if (itemOpt.isEmpty()) {
            throw new IllegalArgumentException("Item not found");
        }
        
        Item item = itemOpt.get();
        
        // 2. Verify item belongs to this player
        if (!item.getGameSession().getId().equals(session.getId())) {
            throw new IllegalArgumentException("Item does not belong to this player");
        }
        
        // 3. Calculate sell price (50% of purchase price)
        int sellPrice = item.getPricePaid() / 2;
        
        // 4. Refund coins to player
        session.setCoins(session.getCoins() + sellPrice);
        sessionRepository.save(session);
        
        // 5. Remove item from inventory
        itemRepository.delete(item);
        
        logger.info("Player {} sold {} for {} coins", 
            session.getPlayerName(), item.getItemStats().getItemName(), sellPrice);
    }
}
