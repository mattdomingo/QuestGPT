package com.questgpt.backend.util;

import com.questgpt.backend.dto.SessionView;
import com.questgpt.backend.entity.Item;
import com.questgpt.backend.entity.ItemStats;
import com.questgpt.backend.entity.GameSession;
import com.questgpt.backend.entity.Enemy;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Central place to convert entities to frontend-friendly DTOs (SessionView)
 */
public final class Mappers {

    //private (no instantiation: static methods only)
    private Mappers() {}

    /**
     * Convert current game session and messages into a frontend-friendly snapshot (SessionView)
     * 
     */
    public static SessionView toSessionView(GameSession session, List<String> messages, List<Item> inventory, List<SessionView.ItemView> storeItems){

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

        //enemy info (can be null)
        Enemy enemy = getEnemySafely(session);
        if(enemy != null){
            view.setEnemyName(enemy.getName());
            view.setEnemyHp(safeInt(enemy.getHp()));
            view.setEnemyDamage(safeInt(enemy.getDamage()));
            //enemy stamina?
        } else {
            view.setEnemyName(null);
            view.setEnemyHp(null);
            view.setEnemyDamage(null);
            //enemy stamina?
        }

        //inventory (list of entity -> list of DTO)
        List<SessionView.ItemView> inv = inventory!= null ?
            inventory.stream()
                .filter(item -> item != null)
                .map(Mappers::fromItemEntity) //convert each Item to SessionView.ItemView (frontend friendly dto)
                .collect(Collectors.toList())
            : Collections.emptyList();
        view.setInventory(inv);

        // store items (will already be converted to DTOs by StoreService)
        view.setStoreItems(storeItems != null ? storeItems : Collections.emptyList());

        //messages
        view.setMessages(messages != null ? messages : Collections.emptyList());

        return view;
    }

    /**
     * Convert Item entity to frontend-friendly DTO
     */
    public static SessionView.ItemView fromItemEntity(Item item){
        if(item == null || item.getItemStats() == null) return null;

        ItemStats stats = item.getItemStats();
        return new SessionView.ItemView(
            item.getId(),
            stats.getItemName(),
            stats.getItemType(),
            item.getPricePaid(),
            stats.getDescription(),
            1 // Items don't stack - each is unique instance
        );
    }

    /**
     * Convert ItemStats template to frontend-friendly DTO
     * Used for displaying store inventory
     */
    public static SessionView.ItemView fromItemStatsEntity(ItemStats stats){
        if(stats == null) return null;

        return new SessionView.ItemView(
            stats.getId(),
            stats.getItemName(),
            stats.getItemType(),
            stats.getBaseCost(),
            stats.getDescription(),
            1 //default quantity 1 for store items
        );
    }

    /**
     * ItemView builder for convenince
     * to be called in Service files
     */
    public static SessionView.ItemView toItemView(Long id, String name, String kind, int price, String description, int quantity){
        return new SessionView.ItemView(id, name, kind, price, description, quantity);
    }


    //helpers

    //get enemy safely (may be null)
    private static Enemy getEnemySafely(GameSession session) {
        try {
            return session.getCurrentEnemy();
        } catch (Exception e) {
            return null;
        }
    }

    //handle possible null Integer values
    private static int safeInt(Integer n){
        return n == null ? 0 : n;
    }


}