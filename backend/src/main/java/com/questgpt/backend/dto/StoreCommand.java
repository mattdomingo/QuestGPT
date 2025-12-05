package com.questgpt.backend.dto;

/**
 * Command sent to backend for STORE phase interactions
 * Example JSON:
 * { "action": "BUY", "itemId": 1 }
 */
public class StoreCommand {

    //enum for all possible store actions
    public enum StoreAction {
        BUY,    //buy item by index
        @Deprecated SELL,   //deprecated - no longer supported
        DONE,   //exit store phase
        @Deprecated LIST,   //deprecated - inventory always shown
        UNKNOWN //unrecognized command
    }

    //fields
    private StoreAction action;
    private Long itemId; 
    
    //constructors
    public StoreCommand() {}

    public StoreCommand(StoreAction action, Long itemId) {
        this.action = action;
        this.itemId = itemId;
    }

    //getters and setters
    public StoreAction getAction() {
        return action;
    }
    public void setAction(StoreAction action) {
        this.action = action;
    }
    public Long getItemId() {
        return itemId;
    }
    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    //toString
    @Override
    public String toString(){
        return "StoreCommand{action=" + action + ", itemId=" + itemId + "}";
    }
}