package com.questgpt.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.dto.StoreCommand;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.repository.GameSessionRepository;
import com.questgpt.backend.repository.ShopEventRepository;

@SpringBootTest
@Transactional
class StoreServiceTest {

    @Autowired
    private StoreService storeService;
    
    @Autowired
    private GameSessionRepository sessionRepo;
    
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
        // Stats will be initialized by GameSession logic or defaults
        testSession.setCurrentPhase(GameSession.GamePhase.SHOP);
        testSession = sessionRepo.save(testSession);

        // Create test shop
        testShop = new ShopEvent(testSession, "Test NPC", "Test NPC Description", 
                                 "Test Type");
        testShop = shopRepo.save(testShop);
    }

    @Test
    void testBuyUpgradeSuccess() {
        // Initial Weapon Level is 1. Cost for Level 2 is based on calculation (10*2 + 4*5 = 40?).
        // Let's verify levels before
        assertEquals(1, testSession.getWeaponLevel());
        
        // Execute Buy command for index 0 (Weapon)
        StoreCommand cmd = new StoreCommand(StoreCommand.StoreAction.BUY, 0L);
        SessionView result = storeService.handleStoreAction(testSession.getSessionToken(), cmd);
        
        // Verify level increased
        GameSession updatedSession = sessionRepo.findById(testSession.getId()).orElseThrow();
        assertEquals(2, updatedSession.getWeaponLevel());
        
        // Verify coins deducted (Cost for L2 weapon)
        assertTrue(updatedSession.getCoins() < 100);
        
        // Verify message
        assertTrue(result.getMessages().stream().anyMatch(m -> m.contains("Successfully upgraded")));
    }

    @Test
    void testBuyUpgradeInsufficientCoins() {
        // Set player to have 0 coins
        testSession.setCoins(0);
        testSession = sessionRepo.save(testSession);

        // Try to buy weapon upgrade
        StoreCommand cmd = new StoreCommand(StoreCommand.StoreAction.BUY, 0L);
        SessionView result = storeService.handleStoreAction(testSession.getSessionToken(), cmd);

        // Verify level did NOT increase
        GameSession updatedSession = sessionRepo.findById(testSession.getId()).orElseThrow();
        assertEquals(1, updatedSession.getWeaponLevel());

        // Verify error message
        assertTrue(result.getMessages().stream().anyMatch(m -> m.contains("Not enough coins")));
    }

    @Test
    void testSellItemDisabled() {
        StoreCommand cmd = new StoreCommand(StoreCommand.StoreAction.SELL, 0L);
        SessionView result = storeService.handleStoreAction(testSession.getSessionToken(), cmd);
        
        assertTrue(result.getMessages().stream().anyMatch(m -> m.contains("Selling is no longer available")));
    }
    
    @Test
    void testViewCommandShowsShopContext() {
        testSession.setCurrentPhase(GameSession.GamePhase.WELCOME);
        sessionRepo.save(testSession);
        
        StoreCommand viewCommand = new StoreCommand();
        SessionView response = storeService.handleStoreAction(testSession.getSessionToken(), viewCommand);
        
        assertEquals("SHOP", response.getPhase());
        assertNotNull(response.getNpcName());
        assertTrue(!response.getStoreItems().isEmpty(), "Store items should be listed when viewing the shop");
        
        // Verify store items are upgrades (Weapon, Armor, Gem)
        assertEquals(3, response.getStoreItems().size());
    }
}
