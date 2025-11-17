package com.questgpt.backend.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.dto.StoreCommand;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import com.questgpt.backend.repository.ShopEventRepository;

@SpringBootTest
@Transactional
class StoreServiceTest {

    @Autowired
    private StoreService storeService;
    
    @Autowired
    private GameSessionRepository sessionRepo;
    
    @Autowired
    private ItemRepository itemRepo;
    
    @Autowired
    private ShopEventRepository shopRepo;

    private GameSession testSession;
    private ShopEvent testShop;

    @BeforeEach
    void setUp() {
        // Create a test game session
        testSession = new GameSession();
        testSession.setSessionToken("test-token-456");
        testSession.setPlayerName("Test Shopper");
        testSession.setBuildType(GameSession.BuildType.BALANCED);
        testSession.setLevel(1);
        testSession.setCoins(100);
        testSession.setCurrentHp(100);
        testSession.setMaxHp(100);
        testSession.setDamage(20);
        testSession.setSpeed(12);
        testSession.setCurrentStamina(100);
        testSession.setMaxStamina(100);
        testSession.setCurrentPhase(GameSession.GamePhase.SHOP);
        testSession = sessionRepo.save(testSession);

        // Create test shop
        testShop = new ShopEvent(testSession, "Test NPC", "Test NPC Description", 
                                 "Test Type");
        testShop = shopRepo.save(testShop);
    }

    @Test
    void testBuyItemSuccess() {
        // Player has 100 coins, buy item at index 0 (Sword costs level * 5 = 5 coins)
        Item purchasedItem = storeService.buyItemByIndex(testSession, 0, testShop);

        // Verify item was purchased
        assertNotNull(purchasedItem);
        assertTrue(purchasedItem.getItemStats().getItemName().contains("Sword"));
        
        // Verify ItemStats was saved to DB
        assertNotNull(purchasedItem.getItemStats().getId());

        // Verify coins were deducted (item costs 5 for level 1)
        GameSession updatedSession = sessionRepo.findById(testSession.getId()).orElseThrow();
        assertEquals(95, updatedSession.getCoins()); // 100 - 5 = 95
    }

    @Test
    void testBuyItemInsufficientCoins() {
        // Set player to have only 3 coins (less than item cost of 5)
        testSession.setCoins(3);
        testSession = sessionRepo.save(testSession);

        // Try to buy item at index 0 that costs 5 coins
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            storeService.buyItemByIndex(testSession, 0, testShop);
        });

        // Verify error message
        assertTrue(exception.getMessage().contains("Not enough coins"));
    }

    @Test
    void testSellItem() {
        // First buy an item at index 0 (costs 5 coins for level 1)
        Item purchasedItem = storeService.buyItemByIndex(testSession, 0, testShop);
        
        // Get updated coin count after purchase
        testSession = sessionRepo.findById(testSession.getId()).orElseThrow();
        int coinsAfterPurchase = testSession.getCoins(); // Should be 95

        // Sell the item
        storeService.sellItem(testSession, purchasedItem.getId());

        // Verify coins were refunded (50% of purchase price = 2 coins)
        testSession = sessionRepo.findById(testSession.getId()).orElseThrow();
        assertEquals(coinsAfterPurchase + 2, testSession.getCoins()); // 95 + 2 = 97

        // Verify item was removed from inventory
        List<Item> inventory = itemRepo.findByGameSession(testSession);
        assertTrue(inventory.isEmpty());
    }

    @Test
    void testBuyDoesNotResetInventoryWithinSameShop() {
        // Simulate entering the shop from another phase
        testSession.setCurrentPhase(GameSession.GamePhase.STORY);
        sessionRepo.save(testSession);

        StoreCommand buyCommand = new StoreCommand(StoreCommand.StoreAction.BUY, 0L);

        // First purchase should succeed and create a new shop visit
        SessionView firstVisit = storeService.handleStoreAction(testSession.getSessionToken(), buyCommand);
        assertNotNull(firstVisit);

        // Attempt to buy the same index again during the same visit
        SessionView secondVisit = storeService.handleStoreAction(testSession.getSessionToken(), buyCommand);

        assertTrue(secondVisit.getMessages().stream()
            .anyMatch(msg -> msg.contains("already been purchased")),
            "Second purchase should report the item was already bought");
    }
    
    @Test
    void testViewCommandShowsShopContext() {
        testSession.setCurrentPhase(GameSession.GamePhase.WELCOME);
        sessionRepo.save(testSession);
        
        StoreCommand viewCommand = new StoreCommand(StoreCommand.StoreAction.VIEW, null);
        SessionView response = storeService.handleStoreAction(testSession.getSessionToken(), viewCommand);
        
        assertEquals("SHOP", response.getPhase());
        assertNotNull(response.getNpcName());
        assertTrue(response.getStoreItems().size() > 0, "Store items should be listed when viewing the shop");
    }
}
