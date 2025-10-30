package com.questgpt.backend.dto;

import com.questgpt.backend.entity.GameSession.BuildType;

/**
 * Sent by frontend when creating player's character
 * 
 * Example JSON:
 * { "name": "Bob", "buildType": "BALANCED" }
 */
public class CreateCharacterRequest{

    // fields
    private String name;
    private BuildType buildType; // HEAVY, BALANCED, LIGHT

    // constructors
    public CreateCharacterRequest() {}

    public CreateCharacterRequest(String name, BuildType buildType) {
        this.name = name;
        this.buildType = buildType;
    }

    // getters and setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BuildType getBuildType() {
        return buildType;
    }

    public void setBuildType(BuildType buildType) {
        this.buildType = buildType;
    }

    // toString
    @Override
    public String toString(){
        return "CreateCharacterRequest{name='" + name + "', buildType=" + buildType + "}";
    }

}