package com.questgpt.backend.service;

import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ItemStats;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ItemRepository;
import com.questgpt.backend.repository.ItemStatsRepository;
import com.questgpt.backend.repository.ShopEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class StoreServiceTest {

    @Autowired
    private StoreService storeService;

    @Autowired
    private GameSessionRepository sessionRepo;

    @Autowired
    private ItemStatsRepository itemStatsRepo;

    @Autowired
    private ItemRepository itemRepo;

    @Autowired
    private ShopEventRepository shopRepo;

    private GameSession testSession;
    private ItemStats testItemStats;
    private ShopEvent testShop;

    @BeforeEach
    void setUp() {
        // Create a test game session
        testSession = new GameSession();
        testSession.setSessionToken("test-token-456");
        testSession.setPlayerName("Test Shopper");
        testSession.setBuildType(GameSession.BuildType.Balanced);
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

        // Create test item stats
        testItemStats = new ItemStats();
        testItemStats.setItemName("Test Sword");
        testItemStats.setItemType("Weapon");
        testItemStats.setBaseCost(50);
        testItemStats.setLevelGenerated(1);
        testItemStats.setDamageBonus(5);
        testItemStats.setDefenseBonus(0);
        testItemStats.setSpeedBonus(0);
        testItemStats.setHpBonus(0);
        testItemStats = itemStatsRepo.save(testItemStats);

        // Create test shop
        testShop = new ShopEvent(testSession, "Test Shop", "Test Description", 
                                 "Test Appearance", "Test Personality", "Weapon");
        testShop = shopRepo.save(testShop);
    }

    @Test
    void testBuyItemSuccess() {
        // Player has 100 coins, item costs 50
        Item purchasedItem = storeService.buyItem(testSession, testItemStats.getId(), testShop);

        // Verify item was purchased
        assertNotNull(purchasedItem);
        assertEquals("Test Sword", purchasedItem.getItemStats().getItemName());
        assertEquals(50, purchasedItem.getPricePaid());

        // Verify coins were deducted
        GameSession updatedSession = sessionRepo.findById(testSession.getId()).orElseThrow();
        assertEquals(50, updatedSession.getCoins()); // 100 - 50 = 50
    }

    @Test
    void testBuyItemInsufficientCoins() {
        // Set player to have only 30 coins
        testSession.setCoins(30);
        testSession = sessionRepo.save(testSession);

        // Try to buy item that costs 50 coins
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            storeService.buyItem(testSession, testItemStats.getId(), testShop);
        });

        // Verify error message
        assertTrue(exception.getMessage().contains("Not enough coins"));
    }

    @Test
    void testSellItem() {
        // First buy an item
        Item purchasedItem = storeService.buyItem(testSession, testItemStats.getId(), testShop);
        
        // Get updated coin count after purchase
        testSession = sessionRepo.findById(testSession.getId()).orElseThrow();
        int coinsAfterPurchase = testSession.getCoins(); // Should be 50

        // Sell the item
        storeService.sellItem(testSession, purchasedItem.getId());

        // Verify coins were refunded (50% of purchase price)
        testSession = sessionRepo.findById(testSession.getId()).orElseThrow();
        assertEquals(coinsAfterPurchase + 25, testSession.getCoins()); // 50 + 25 = 75

        // Verify item was removed from inventory
        List<Item> inventory = itemRepo.findByGameSession(testSession);
        assertTrue(inventory.isEmpty());
    }
}
