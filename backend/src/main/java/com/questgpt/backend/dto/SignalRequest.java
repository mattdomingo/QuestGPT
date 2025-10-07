/**
 * SignalRequest.java
 * 
 * Data Transfer Object (DTO) for incoming signal requests from the frontend.
 * This class encapsulates the data sent by the client when making a signal request
 * to the backend API.
 * 
 * Primary Purpose:
 * - Represents the structure of data received in POST requests to /api/signal
 * - Contains a message field to carry information from the frontend
 * - Provides automatic JSON deserialization through Spring Boot's request body mapping
 * - Includes standard getters/setters for data access and manipulation
 * 
 * This DTO is used by SignalController to receive and process client requests.
 */

package com.questgpt.backend.dto;

public class SignalRequest {
    private String message;

    public SignalRequest() {
    }

    public SignalRequest(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}

