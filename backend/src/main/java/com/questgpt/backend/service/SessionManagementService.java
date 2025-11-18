/**
 * SessionManagementService.java
 * 
 * Service layer for managing game session lifecycle operations.
 * Handles creation, retrieval, and maintenance of player game sessions.
 * 
 * Primary Purpose:
 * - Create new game sessions with unique tokens
 * - Retrieve sessions by token
 * - Update session activity timestamps
 * - Provide business logic layer between controller and repository
 * 
 * Key Operations:
 * - Generate secure session tokens
 * - Initialize player stats based on build type
 * - Persist sessions to database
 * - Track session activity for expiration management
 */

package com.questgpt.backend.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.entity.Enemy;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ItemStats;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.EnemyRepository;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import com.questgpt.backend.repository.ShopEventRepository;
import com.questgpt.backend.util.Mappers;
import com.questgpt.backend.util.SessionTokenGenerator;

@Service
public class SessionManagementService {
    
    private final GameSessionRepository sessionRepository;
    private final ItemRepository itemRepository;
    private final EnemyRepository enemyRepository;
    private final ShopEventRepository shopEventRepository;
    private StoreService storeService;  // Lazy-loaded to avoid circular dependency
    
    public SessionManagementService(GameSessionRepository sessionRepository,
                                   ItemRepository itemRepository,
                                   EnemyRepository enemyRepository,
                                   ShopEventRepository shopEventRepository) {
        this.sessionRepository = sessionRepository;
        this.itemRepository = itemRepository;
        this.enemyRepository = enemyRepository;
        this.shopEventRepository = shopEventRepository;
    }
    
    /**
     * Setter for StoreService to break circular dependency
     * Called by Spring after bean initialization
     */
    @org.springframework.beans.factory.annotation.Autowired
    public void setStoreService(StoreService storeService) {
        this.storeService = storeService;
    }
    
    /**
     * Create a new game session
     * 
     * @param playerName Name chosen by the player
     * @param buildType Character build type (Heavy, Light, Balanced)
     * @return The created and persisted GameSession entity
     */
    @Transactional
    public GameSession createSession(String playerName, GameSession.BuildType buildType) {
        // Generate unique session token
        String token = SessionTokenGenerator.generateToken();
        
        // Create new session with player choices
        GameSession session = new GameSession(token, playerName, buildType);
        
        // Save to database
        return sessionRepository.save(session);
    }
    
    /**
     * Retrieve a game session by its token
     * 
     * @param token The unique session token
     * @return Optional containing the GameSession if found, empty otherwise
     */
    public Optional<GameSession> getSessionByToken(String token) {
        return sessionRepository.findBySessionToken(token);
    }
    
    /**
     * Update the last active timestamp for a session
     * Used to track session activity and prevent premature expiration
     * 
     * @param sessionId The ID of the session to update
     */
    @Transactional
    public void updateLastActive(Integer sessionId) {
        sessionRepository.findById(sessionId).ifPresent(session -> {
            session.setLastActiveAt(LocalDateTime.now());
            sessionRepository.save(session);
        });
    }
    
    /**
     * Retrieve all game sessions from the database
     * For testing and debugging purposes
     * 
     * @return List of all GameSession entities
     */
    public java.util.List<GameSession> getAllSessions() {
        return sessionRepository.findAll();
    }
    
    /**
     * Build a complete SessionView from a GameSession
     * This loads all related data (inventory, enemies, shop) to provide
     * the frontend with everything needed to resume the game state
     * 
     * @param session The GameSession entity
     * @return SessionView with complete game state
     */
    @Transactional(readOnly = true)
    public SessionView buildSessionView(GameSession session) {
        // Load player's inventory
        List<Item> inventory = itemRepository.findByGameSession(session);
        
        // Load current enemy if in FIGHT phase
        Enemy currentEnemy = null;
        if (session.getCurrentPhase() == GameSession.GamePhase.FIGHT) {
            List<Enemy> activeEnemies = enemyRepository.findByGameSession(session);
            currentEnemy = activeEnemies.stream()
                .filter(e -> e.getHp() > 0)
                .findFirst()
                .orElse(null);
        }
        
        // Load current shop if in SHOP phase
        ShopEvent currentShop = null;
        List<SessionView.ItemView> storeItems = new ArrayList<>();
        if (session.getCurrentPhase() == GameSession.GamePhase.SHOP) {
            List<ShopEvent> shops = shopEventRepository.findByGameSessionOrderByVisitTimeDesc(session);
            if (!shops.isEmpty()) {
                currentShop = shops.get(0);
                
                // Generate store inventory and filter out already purchased items
                if (storeService != null) {
                    List<ItemStats> fullInventory = storeService.generateStoreInventory(session.getLevel());
                    List<Item> itemsPurchasedInShop = itemRepository.findByShopEvent(currentShop);
                    
                    // Determine which indices have been purchased
                    List<Integer> purchasedIndices = new ArrayList<>();
                    for (Item item : itemsPurchasedInShop) {
                        for (int i = 0; i < fullInventory.size(); i++) {
                            if (fullInventory.get(i).getItemName().equals(item.getItemStats().getItemName())) {
                                purchasedIndices.add(i);
                                break;
                            }
                        }
                    }
                    
                    // Filter out purchased items and convert to ItemView with index as ID
                    for (int i = 0; i < fullInventory.size(); i++) {
                        if (!purchasedIndices.contains(i)) {
                            ItemStats stats = fullInventory.get(i);
                            // Use index as ID so frontend knows which item to buy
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
                }
            }
        }
        
        // Build context-appropriate messages based on phase
        List<String> messages = buildWelcomeMessages(session, currentEnemy, currentShop);
        
        // Convert to SessionView using Mappers utility
        return Mappers.toSessionView(session, messages, inventory, storeItems, currentEnemy, currentShop);
    }
    
    /**
     * Build welcome/context messages based on current game phase
     * Helps player understand where they are in the game
     * 
     * @param session Current game session
     * @param currentEnemy Current enemy (null if not in combat)
     * @param currentShop Current shop (null if not in shop)
     * @return List of context messages
     */
    private List<String> buildWelcomeMessages(GameSession session, Enemy currentEnemy, ShopEvent currentShop) {
        List<String> messages = new ArrayList<>();
        
        switch (session.getCurrentPhase()) {
            case WELCOME:
                messages.add("Welcome back, " + session.getPlayerName() + "!");
                messages.add("Your adventure awaits. Type 'fight' to begin combat or 'shop' to visit the store.");
                break;
                
            case FIGHT:
                if (currentEnemy != null) {
                    messages.add("You're in combat with " + currentEnemy.getName() + "!");
                    messages.add("Enemy HP: " + currentEnemy.getHp() + " | Your HP: " + session.getCurrentHp());
                    messages.add("Choose your action: attack, dodge, rest, or switch weapon.");
                } else {
                    messages.add("Ready for battle! Type 'fight' to face a new enemy.");
                }
                break;
                
            case SHOP:
                if (currentShop != null) {
                    messages.add("Welcome to the shop! " + currentShop.getNpcDescription());
                    messages.add("You can buy items, sell equipment, or type 'done' to leave.");
                } else {
                    messages.add("Welcome to the shop!");
                    messages.add("Browse items and type 'buy item [id]' to purchase.");
                }
                break;
                
            case STORY:
                messages.add("Continue your journey, " + session.getPlayerName() + ".");
                messages.add("Type 'fight' to face your next challenge.");
                break;
                
            case REWARD:
                messages.add("Victory! You've defeated your enemy.");
                messages.add("Choose your next action: 'fight' to continue or 'shop' to visit the store.");
                break;
                
            case GAME_OVER:
                messages.add("Game Over. Your adventure has ended.");
                messages.add("Start a new game to try again!");
                break;
                
            default:
                messages.add("Welcome back, " + session.getPlayerName() + "!");
                break;
        }
        
        return messages;
    }
}

