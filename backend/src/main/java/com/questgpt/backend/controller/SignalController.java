/**
 * SignalController.java
 * 
 * REST API controller for handling signal/communication endpoints in the QuestGPT backend.
 * This controller manages HTTP requests to the /api path and provides endpoints for
 * frontend-backend communication testing and signal handling.
 * 
 * Primary Purpose:
 * - Provides a POST endpoint at /api/signal to receive and acknowledge signals from the frontend
 * - Accepts SignalRequest objects containing messages or data from the client
 * - Returns SignalResponse objects with confirmation messages and status information
 * - Serves as a basic communication test endpoint to verify frontend-backend connectivity
 * 
 * This controller is essential for establishing and testing the communication pipeline
 * between the React frontend and Spring Boot backend.
 */

package com.questgpt.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.questgpt.backend.dto.SignalRequest;
import com.questgpt.backend.dto.SignalResponse;

@RestController
@RequestMapping("/api")
public class SignalController {

    @PostMapping("/signal")
    public ResponseEntity<SignalResponse> handleSignal(@RequestBody SignalRequest request) {
        // Create response message
        String confirmationMessage = "Signal received successfully";
        if (request != null && request.getMessage() != null && !request.getMessage().isEmpty()) {
            confirmationMessage += ": " + request.getMessage();
        }

        // Return response with HTTP 200 OK status
        SignalResponse response = new SignalResponse(confirmationMessage, "success");
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}

