package com.questgpt.backend.dto;

/**
 * Command sent to backend for FIGHT phase interactions
 * Example JSON:
 * { "action": "ATTACK" }
 */
public class FightCommand{

    //enum for all possible fight actions
    public enum FightAction {
        ATTACK,
        DODGE,
        REST, //recover stamina
        UNKNOWN //unrecognized command
    }

    //fields
    private FightAction action;
    private Long weaponId; //reserved for future weapon switching feature

    //constructors
    public FightCommand() {}

    public FightCommand(FightAction action, Long weaponId) {
        this.action = action;
        this.weaponId = weaponId;
    }

    //getters and setters
    public FightAction getAction() {
        return action;
    }
    public void setAction(FightAction action) {
        this.action = action;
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
        return "FightCommand{action=" + action + ", weaponId=" + weaponId + "}";
    }


}