package com.questgpt.backend.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.entity.Enemy;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.ShopEvent;
import com.questgpt.backend.util.ItemFactory.ItemAttributes;
import com.questgpt.backend.util.ItemFactory.ItemType;

/**
 * Central place to convert entities to frontend-friendly DTOs (SessionView)
 */
public final class Mappers {

    //private (no instantiation: static methods only)
    private Mappers() {}

    /**
     * Convert current game session and messages into a frontend-friendly snapshot (SessionView)
     */
    public static SessionView toSessionView(GameSession session, List<String> messages, List<SessionView.ItemView> storeItems, Enemy currentEnemy){
        return toSessionView(session, messages, storeItems, currentEnemy, null);
    }

    /**
     * Convert current game session and messages into a frontend-friendly snapshot (SessionView)
     * Overload with ShopEvent for NPC information
     */
    public static SessionView toSessionView(GameSession session, List<String> messages, List<SessionView.ItemView> storeItems, Enemy currentEnemy, ShopEvent currentShop){

        SessionView view = new SessionView();

        //session id and phase
        view.setSessionToken(session.getSessionToken());
        view.setPhase(session.getCurrentPhase() != null ? session.getCurrentPhase().name() : "UNKNOWN");

        //player info
        view.setPlayerName(session.getPlayerName());
        view.setBuildType(session.getBuildType() != null ? session.getBuildType().name() : null);
        view.setCurrentHp(session.getCurrentHp());
        view.setMaxHp(session.getMaxHp());
        view.setDamage(session.getDamage());
        view.setCurrentStamina(session.getCurrentStamina());
        view.setMaxStamina(session.getMaxStamina());
        view.setLevel(session.getLevel());
        view.setCoins(session.getCoins());
        view.setEnemiesDefeated(session.getEnemiesDefeated());

        //enemy info (can be null if not in combat)
        if(currentEnemy != null){
            view.setEnemyName(currentEnemy.getName());
            view.setEnemyHp(safeInt(currentEnemy.getHp()));
            view.setEnemyDamage(safeInt(currentEnemy.getDamage()));
            view.setEnemyStamina(safeInt(currentEnemy.getCurrentStamina()));
        } else {
            view.setEnemyName(null);
            view.setEnemyHp(null);
            view.setEnemyDamage(null);
            view.setEnemyStamina(null);
        }

        //npc info (can be null if not in shop)
        if(currentShop != null){
            view.setNpcName(currentShop.getNpcName());
            view.setNpcDescription(currentShop.getNpcDescription());
        } else {
            view.setNpcName(null);
            view.setNpcDescription(null);
        }

        //inventory - Generated from GameSession item levels
        List<SessionView.ItemView> inv = new ArrayList<>();
        if (session.getBuildType() != null) {
            // Weapon
            ItemAttributes weapon = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.WEAPON, session.getWeaponLevel());
            inv.add(toItemView(0L, weapon.getName(), "WEAPON", 0, weapon.getDescription(), 1));
            
            // Armor
            ItemAttributes armor = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.ARMOR, session.getArmorLevel());
            inv.add(toItemView(1L, armor.getName(), "ARMOR", 0, armor.getDescription(), 1));
            
            // Gem
            ItemAttributes gem = ItemFactory.getItemAttributes(session.getBuildType(), ItemType.GEM, session.getGemLevel());
            inv.add(toItemView(2L, gem.getName(), "GEM", 0, gem.getDescription(), 1));
        }
        view.setInventory(inv);

        // store items 
        view.setStoreItems(storeItems != null ? storeItems : Collections.emptyList());

        //messages
        view.setMessages(messages != null ? messages : Collections.emptyList());

        return view;
    }

    /**
     * ItemView builder for convenience
     */
    public static SessionView.ItemView toItemView(Long id, String name, String kind, int price, String description, int quantity){
        return new SessionView.ItemView(id, name, kind, price, description, quantity);
    }


    //helpers

    //handle possible null Integer values
    private static int safeInt(Integer n){
        return n == null ? 0 : n;
    }
}
