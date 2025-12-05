package com.questgpt.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.dto.StoreCommand;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ShopEventRepository;
import com.questgpt.backend.util.ItemFactory;
import com.questgpt.backend.util.ItemFactory.ItemAttributes;
import com.questgpt.backend.util.ItemFactory.ItemType;
import com.questgpt.backend.util.Mappers;
import com.questgpt.backend.util.NpcNameGenerator;


/**
 * StoreService.java
 * 
 * Service layer for handling shop/store workflows
 * Manages store inventory generation and item purchasing
 * Integrates with LLM service to generate dynamic NPC descriptions
 */
@Service
public class StoreService {
    
    private final GameSessionRepository sessionRepo;
    private final ShopEventRepository shopRepo;
    private final LlmService llmService;
    private final StoryService storyService;
    
    public StoreService(GameSessionRepository sessionRepo,
                       ShopEventRepository shopRepo,
                       LlmService llmService,
                       StoryService storyService) {
        this.sessionRepo = sessionRepo;
        this.shopRepo = shopRepo;
        this.llmService = llmService;
        this.storyService = storyService;
    }
    
    /**
     * Handle a store action command from the player
     * 
     * @param token Session token for authentication
     * @param command Store command (BUY, DONE) or null for simple viewing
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
        
        // 3. Generate store inventory (Upgrades)
        List<SessionView.ItemView> storeItems = generateStoreInventory(session);
        
        // 7. Process action based on command type
        List<String> messages = new ArrayList<>();
        if (!alreadyInShop) {
            messages.add("You enter the shop and are greeted by " + currentShop.getNpcName() + ".");
            // NPC description is set via npcDescription field in Mappers, not in messages
        }
        
        StoreCommand.StoreAction action = (command != null) ? command.getAction() : null;

        if (action == null) {
            // No action specified - just show the shop
            if (alreadyInShop) {
                messages.add(currentShop.getNpcName() + " shows you the available items.");
            }
        } else {
            @SuppressWarnings("deprecation") // Intentionally handling deprecated actions to provide user feedback
            StoreCommand.StoreAction actionToProcess = action;
            switch (actionToProcess) {
                case BUY:
                    // Purchase an item by index (1=Weapon, 2=Armor, 3=Gem, 4=Candy Bar, 5=Gatorade)
                    if (command.getItemId() == null) {
                        messages.add("Error: No item index provided. Use 'buy item 1' (Weapon), 'buy item 2' (Armor), 'buy item 3' (Gem), 'buy item 4' (Candy Bar), or 'buy item 5' (Gatorade).");
                    } else {
                        try {
                            int itemIndex = command.getItemId().intValue();
                            String purchasedItemName = buyUpgradeByIndex(session, itemIndex, currentShop);
                            if (itemIndex <= 3) {
                                messages.add("Successfully upgraded to: " + purchasedItemName);
                            } else {
                                messages.add("Successfully purchased: " + purchasedItemName);
                            }
                            
                            // Refresh inventory to show new upgrades/prices
                            storeItems = generateStoreInventory(session);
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
                    
                case UNKNOWN:
                    // Unrecognized command - show helpful error
                    throw new IllegalArgumentException(
                        "Unrecognized command. Valid actions: 'buy item [1-5]' or 'done'");
                    
                default:
                    break;
            }
        }
        
        // 9. Return SessionView with store items and NPC info
        return Mappers.toSessionView(session, messages, storeItems, null, currentShop);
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
     * Generate store inventory items (Upgrades and Healing) based on player's current state
     * 
     * @param session The game session
     * @return List of ItemView representing available upgrades and healing items
     */
    public List<SessionView.ItemView> generateStoreInventory(GameSession session) {
        List<SessionView.ItemView> items = new ArrayList<>();
        
        // Weapon Upgrade
        ItemAttributes weapon = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.WEAPON, session.getWeaponLevel() + 1);
        items.add(Mappers.toItemView(1L, "[1] Upgrade: " + weapon.getName(), "WEAPON", weapon.getCost(), weapon.getDescription(), 1));
        
        // Armor Upgrade
        ItemAttributes armor = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.ARMOR, session.getArmorLevel() + 1);
        items.add(Mappers.toItemView(2L, "[2] Upgrade: " + armor.getName(), "ARMOR", armor.getCost(), armor.getDescription(), 1));
        
        // Gem Upgrade
        ItemAttributes gem = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.GEM, session.getGemLevel() + 1);
        items.add(Mappers.toItemView(3L, "[3] Upgrade: " + gem.getName(), "GEM", gem.getCost(), gem.getDescription(), 1));
        
        // Full Heal - restores HP to max
        int healCost = calculateHealingCost(session.getHealPurchaseCount() + 1);
        items.add(Mappers.toItemView(4L, "[4] Candy Bar", "CONSUMABLE", healCost, 
            "Completely restores your HP to maximum.", 1));
        
        // Full Stamina - restores stamina to max
        int staminaCost = calculateHealingCost(session.getStaminaPurchaseCount() + 1);
        items.add(Mappers.toItemView(5L, "[5] Gatorade", "CONSUMABLE", staminaCost, 
            "Completely restores your stamina to maximum.", 1));
        
        return items;
    }
    
    /**
     * Calculate cost for healing items based on purchase count
     * Uses same formula as equipment upgrades: 10 * level + (level^2 * 5)
     * 
     * @param purchaseNumber The nth purchase (1-based)
     * @return Cost in coins
     */
    private int calculateHealingCost(int purchaseNumber) {
        return 10 * purchaseNumber + (purchaseNumber * purchaseNumber * 5);
    }
    
    /**
     * Purchase an item by index
     * 
     * @param session The game session
     * @param itemIndex Index of the item (1=Weapon, 2=Armor, 3=Gem, 4=Candy Bar, 5=Gatorade)
     * @param currentShop Current shop event (for tracking purchases)
     * @return Name of the purchased item
     */
    @Transactional
    public String buyUpgradeByIndex(GameSession session, int itemIndex, ShopEvent currentShop) {
        int cost = 0;
        String newItemName = "";
        
        switch (itemIndex) {
            case 1: // Weapon
                ItemAttributes weapon = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.WEAPON, session.getWeaponLevel() + 1);
                cost = weapon.getCost();
                newItemName = weapon.getName();
                if (session.getCoins() >= cost) {
                    session.setWeaponLevel(session.getWeaponLevel() + 1);
                } else {
                    throw new IllegalArgumentException("Not enough coins. Need " + cost);
                }
                break;
            case 2: // Armor
                ItemAttributes armor = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.ARMOR, session.getArmorLevel() + 1);
                cost = armor.getCost();
                newItemName = armor.getName();
                if (session.getCoins() >= cost) {
                    session.setArmorLevel(session.getArmorLevel() + 1);
                } else {
                    throw new IllegalArgumentException("Not enough coins. Need " + cost);
                }
                break;
            case 3: // Gem
                ItemAttributes gem = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.GEM, session.getGemLevel() + 1);
                cost = gem.getCost();
                newItemName = gem.getName();
                if (session.getCoins() >= cost) {
                    session.setGemLevel(session.getGemLevel() + 1);
                } else {
                    throw new IllegalArgumentException("Not enough coins. Need " + cost);
                }
                break;
            case 4: // Candy Bar (Full Heal)
                cost = calculateHealingCost(session.getHealPurchaseCount() + 1);
                newItemName = "Candy Bar";
                if (session.getCoins() >= cost) {
                    session.setCurrentHp(session.getMaxHp());
                    session.setHealPurchaseCount(session.getHealPurchaseCount() + 1);
                } else {
                    throw new IllegalArgumentException("Not enough coins. Need " + cost);
                }
                break;
            case 5: // Gatorade (Full Stamina)
                cost = calculateHealingCost(session.getStaminaPurchaseCount() + 1);
                newItemName = "Gatorade";
                if (session.getCoins() >= cost) {
                    session.setCurrentStamina(session.getMaxStamina());
                    session.setStaminaPurchaseCount(session.getStaminaPurchaseCount() + 1);
                } else {
                    throw new IllegalArgumentException("Not enough coins. Need " + cost);
                }
                break;
            default:
                throw new IllegalArgumentException("Invalid item index. Choose 1-5.");
        }
        
        // Deduct coins
        session.setCoins(session.getCoins() - cost);
        
        // Update stats based on new levels (for equipment upgrades)
        if (itemIndex <= 3) {
            session.updateStats();
        }
        
        // Update ShopEvent coins_spent
        currentShop.setCoinsSpent(currentShop.getCoinsSpent() + cost);
        shopRepo.save(currentShop);
        sessionRepo.save(session);
        
        return newItemName;
    }
}

