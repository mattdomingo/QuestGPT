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
        
        // 3. Generate store inventory (Upgrades)
        List<SessionView.ItemView> storeItems = generateStoreInventory(session);
        
        // 7. Process action based on command type
        List<String> messages = new ArrayList<>();
        if (!alreadyInShop) {
            messages.add("You enter the shop and are greeted by " + currentShop.getNpcName() + ".");
            // NPC description is set via npcDescription field in Mappers, not in messages
        }
        
        StoreCommand.StoreAction action = (command != null) ? command.getAction() : null;

        if (action == null || action == StoreCommand.StoreAction.LIST) {
            if (alreadyInShop) {
                messages.add(currentShop.getNpcName() + " shows you the upgrades available.");
            }
        } else {
            switch (action) {
                case BUY:
                    // Purchase an upgrade by index (0=Weapon, 1=Armor, 2=Gem)
                    if (command.getItemId() == null) {
                        messages.add("Error: No item index provided. Use 'buy item 0' (Weapon), 'buy item 1' (Armor), or 'buy item 2' (Gem).");
                    } else {
                        try {
                            int itemIndex = command.getItemId().intValue();
                            String purchasedItemName = buyUpgradeByIndex(session, itemIndex, currentShop);
                            messages.add("Successfully upgraded to: " + purchasedItemName);
                            
                            // Refresh inventory to show new upgrades
                            storeItems = generateStoreInventory(session);
                        } catch (IllegalArgumentException e) {
                            messages.add("Error: " + e.getMessage());
                        }
                    }
                    break;
                    
                case SELL:
                    messages.add("Selling is no longer available. You can only upgrade your equipment.");
                    break;
                    
                case DONE:
                    // Exit shop and transition to next phase
                    session.setCurrentPhase(GameSession.GamePhase.STORY);
                    sessionRepo.save(session);
                    return storyService.handleStoryPhase(token, "");
                    
                case UNKNOWN:
                    // Unrecognized command - show helpful error
                    throw new IllegalArgumentException(
                        "Unrecognized command. Valid actions: 'list', 'buy item [0-2]', or 'done'");
                    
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
     * Generate store inventory items (Upgrades) based on player's current item levels
     * 
     * @param session The game session
     * @return List of ItemView representing available upgrades
     */
    public List<SessionView.ItemView> generateStoreInventory(GameSession session) {
        List<SessionView.ItemView> upgrades = new ArrayList<>();
        
        // Weapon Upgrade
        ItemAttributes weapon = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.WEAPON, session.getWeaponLevel() + 1);
        upgrades.add(Mappers.toItemView(0L, "Upgrade: " + weapon.getName(), "WEAPON", weapon.getCost(), weapon.getDescription(), 1));
        
        // Armor Upgrade
        ItemAttributes armor = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.ARMOR, session.getArmorLevel() + 1);
        upgrades.add(Mappers.toItemView(1L, "Upgrade: " + armor.getName(), "ARMOR", armor.getCost(), armor.getDescription(), 1));
        
        // Gem Upgrade
        ItemAttributes gem = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.GEM, session.getGemLevel() + 1);
        upgrades.add(Mappers.toItemView(2L, "Upgrade: " + gem.getName(), "GEM", gem.getCost(), gem.getDescription(), 1));
        
        return upgrades;
    }
    
    /**
     * Purchase an upgrade by index
     * 
     * @param session The game session
     * @param itemIndex Index of the item to upgrade (0=Weapon, 1=Armor, 2=Gem)
     * @param currentShop Current shop event (for tracking purchases)
     * @return Name of the new item
     */
    @Transactional
    public String buyUpgradeByIndex(GameSession session, int itemIndex, ShopEvent currentShop) {
        int cost = 0;
        String newItemName = "";
        
        switch (itemIndex) {
            case 0: // Weapon
                ItemAttributes weapon = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.WEAPON, session.getWeaponLevel() + 1);
                cost = weapon.getCost();
                newItemName = weapon.getName();
                if (session.getCoins() >= cost) {
                    session.setWeaponLevel(session.getWeaponLevel() + 1);
                } else {
                    throw new IllegalArgumentException("Not enough coins. Need " + cost);
                }
                break;
            case 1: // Armor
                ItemAttributes armor = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.ARMOR, session.getArmorLevel() + 1);
                cost = armor.getCost();
                newItemName = armor.getName();
                if (session.getCoins() >= cost) {
                    session.setArmorLevel(session.getArmorLevel() + 1);
                } else {
                    throw new IllegalArgumentException("Not enough coins. Need " + cost);
                }
                break;
            case 2: // Gem
                ItemAttributes gem = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.GEM, session.getGemLevel() + 1);
                cost = gem.getCost();
                newItemName = gem.getName();
                if (session.getCoins() >= cost) {
                    session.setGemLevel(session.getGemLevel() + 1);
                } else {
                    throw new IllegalArgumentException("Not enough coins. Need " + cost);
                }
                break;
            default:
                throw new IllegalArgumentException("Invalid item index. Choose 0, 1, or 2.");
        }
        
        // Deduct coins
        session.setCoins(session.getCoins() - cost);
        
        // Update stats based on new levels
        session.updateStats();
        
        // Update ShopEvent coins_spent
        currentShop.setCoinsSpent(currentShop.getCoinsSpent() + cost);
        shopRepo.save(currentShop);
        sessionRepo.save(session);
        
        return newItemName;
    }
}

