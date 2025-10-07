/**
 * SignalResponse.java
 * 
 * Data Transfer Object (DTO) for outgoing signal responses from the backend.
 * This class encapsulates the data returned by the server when responding to
 * signal requests from the frontend.
 * 
 * Primary Purpose:
 * - Represents the structure of data sent back to the client from /api/signal endpoint
 * - Contains a message field with confirmation or response information
 * - Contains a status field to indicate the success or state of the operation
 * - Provides automatic JSON serialization through Spring Boot's response body mapping
 * - Includes standard getters/setters for data access and manipulation
 * 
 * This DTO is used by SignalController to construct and send responses to client requests.
 */

package com.questgpt.backend.dto;

public class SignalResponse {
    private String message;
    private String status;

    public SignalResponse() {
    }

    public SignalResponse(String message, String status) {
        this.message = message;
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

