package com.questgpt.backend.dto;

public class NaturalLanguageResponse {
    private boolean success;
    private String message;
    private GameStartResponse gameData;

    public NaturalLanguageResponse() {
    }

    public NaturalLanguageResponse(GameStartResponse gameData) { // GameStartResponse is the data that will be returned to the frontend
        this.gameData = gameData;
        this.success = true;
        this.message = "Natural language response received";
    }

    // Constructor for when the natural language response is not a game start response
    public NaturalLanguageResponse(String errorMessage) {
        this.gameData = null;
        this.success = false;
        this.message = errorMessage;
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
}
