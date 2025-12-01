package com.questgpt.backend.dto;

public class NaturalLanguageResponse {
    private boolean success;
    private String message;
    private GameStartResponse gameData;
    
    // Partial parsing results for multi-step initialization
    private String parsedName;      // Name extracted from input (if any)
    private String parsedBuildType; // Build type extracted from input (if any)
    private String initStep;        // Current initialization step: "name", "build", or "complete"

    public NaturalLanguageResponse() {
    }

    public NaturalLanguageResponse(GameStartResponse gameData) { // GameStartResponse is the data that will be returned to the frontend
        this.gameData = gameData;
        this.success = true;
        this.message = "Natural language response received";
        this.initStep = "complete";
    }

    // Constructor for when the natural language response is not a game start response
    public NaturalLanguageResponse(String errorMessage) {
        this.gameData = null;
        this.success = false;
        this.message = errorMessage;
    }
    
    // Constructor for partial parsing (asking for next step)
    public NaturalLanguageResponse(String message, String parsedName, String parsedBuildType, String initStep) {
        this.success = false;
        this.message = message;
        this.gameData = null;
        this.parsedName = parsedName;
        this.parsedBuildType = parsedBuildType;
        this.initStep = initStep;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public GameStartResponse getGameData() {
        return gameData;
    }

    public void setGameData(GameStartResponse gameData) {
        this.gameData = gameData;
    }
    
    public String getParsedName() {
        return parsedName;
    }
    
    public void setParsedName(String parsedName) {
        this.parsedName = parsedName;
    }
    
    public String getParsedBuildType() {
        return parsedBuildType;
    }
    
    public void setParsedBuildType(String parsedBuildType) {
        this.parsedBuildType = parsedBuildType;
    }
    
    public String getInitStep() {
        return initStep;
    }
    
    public void setInitStep(String initStep) {
        this.initStep = initStep;
    }
}
