package com.questgpt.backend.dto;

/**
 * Command sent to backend for FIGHT phase interactions
 * Example JSON:
 * { "action": "ATTACK", "weaponId": 2}
 */
public class FightCommand{

    //enum for all possible fight actions
    public enum FightAction {
        ATTACK,
        DODGE,
        REST, //recover stamina (maybe include small hp boost?)
        SWITCH_WEAPON //change active weapon to the given weaponId
    }

    //fields
    private FightAction action;
    private Long weaponId; //used only for SWITCH_WEAPON action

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