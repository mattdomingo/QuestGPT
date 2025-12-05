package com.questgpt.backend.dto;

import com.questgpt.backend.entity.Position;

/**
 * Command sent to backend for FIGHT phase interactions
 * Now supports directional combat (LEFT, CENTER, RIGHT)
 * 
 * Example JSON:
 * { "action": "ATTACK", "direction": "LEFT" }
 * { "action": "DODGE", "direction": "CENTER" }
 * { "action": "REST" }
 */
public class FightCommand {

    //enum for all possible fight actions
    public enum FightAction {
        ATTACK,
        DODGE,
        REST, //recover stamina
        UNKNOWN //unrecognized command
    }

    //fields
    private FightAction action;
    private Position direction; // Position for directional combat (LEFT, CENTER, RIGHT)
    private Long weaponId; //reserved for future weapon switching feature

    //constructors
    public FightCommand() {}

    public FightCommand(FightAction action, Position direction) {
        this.action = action;
        this.direction = direction;
    }

    public FightCommand(FightAction action, Position direction, Long weaponId) {
        this.action = action;
        this.direction = direction;
        this.weaponId = weaponId;
    }

    //getters and setters
    public FightAction getAction() {
        return action;
    }
    
    public void setAction(FightAction action) {
        this.action = action;
    }
    
    public Position getDirection() {
        return direction;
    }
    
    public void setDirection(Position direction) {
        this.direction = direction;
    }
    
    public Long getWeaponId() {
        return weaponId;
    }

    public void setWeaponId(Long weaponId) {
        this.weaponId = weaponId;
    }

    //toString
    @Override
    public String toString(){
        return "FightCommand{action=" + action + ", direction=" + direction + ", weaponId=" + weaponId + "}";
    }
}