/**
 * SignalController.java
 * 
 * REST API controller for handling signal/communication endpoints in the QuestGPT backend.
 * This controller manages HTTP requests to the /api path and provides full CRUD endpoints
 * for signal management with database persistence.
 * 
 * Primary Purpose:
 * - POST /api/signal - Create new signal in database
 * - GET /api/signals - Retrieve all signals
 * - GET /api/signal/{id} - Retrieve specific signal by ID
 * - PUT /api/signal/{id} - Update existing signal
 * - DELETE /api/signal/{id} - Delete signal
 * 
 * This controller provides complete database interaction functionality for signals,
 * enabling the frontend to perform all CRUD operations.
 */

package com.questgpt.backend.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.questgpt.backend.dto.SignalRequest;
import com.questgpt.backend.dto.SignalResponse;
import com.questgpt.backend.entity.Signal;
import com.questgpt.backend.service.SignalService;

@RestController
@RequestMapping("/api")
public class SignalController {

    private static final String STATUS_SUCCESS = "success";
    private static final String STATUS_ERROR = "error";
    private static final String MSG_NOT_FOUND = "Signal not found with ID: ";
    
    private final SignalService signalService;

    @Autowired
    public SignalController(SignalService signalService) {
        this.signalService = signalService;
    }

    /**
     * Create a new signal and save it to the database
     */
    @PostMapping("/signal")
    public ResponseEntity<SignalResponse> createSignal(@RequestBody SignalRequest request) {
        if (request == null || request.getMessage() == null || request.getMessage().isEmpty()) {
            SignalResponse response = new SignalResponse("Message cannot be empty", STATUS_ERROR);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        try {
            Signal signal = signalService.createSignal(request.getMessage());
            String message = "Signal created successfully with ID: " + signal.getId();
            SignalResponse response = new SignalResponse(message, STATUS_SUCCESS);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            SignalResponse response = new SignalResponse("Error creating signal: " + e.getMessage(), STATUS_ERROR);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Retrieve all signals from the database
     */
    @GetMapping("/signals")
    public ResponseEntity<List<Signal>> getAllSignals() {
        try {
            List<Signal> signals = signalService.getAllSignals(); //call service
            return ResponseEntity.ok(signals); //return 200 ok and list of signals in JSON format
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Retrieve a specific signal by ID
     */
    @GetMapping("/signal/{id}")
    public ResponseEntity<Object> getSignalById(@PathVariable Integer id) {
        try {
            Optional<Signal> signal = signalService.getSignalById(id);
            if (signal.isPresent()) {
                return ResponseEntity.ok(signal.get());
            } else {
                SignalResponse response = new SignalResponse(MSG_NOT_FOUND + id, STATUS_ERROR);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            SignalResponse response = new SignalResponse("Error retrieving signal: " + e.getMessage(), STATUS_ERROR);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Update an existing signal
     */
    @PutMapping("/signal/{id}")
    public ResponseEntity<SignalResponse> updateSignal(@PathVariable Integer id, @RequestBody SignalRequest request) {
        if (request == null || request.getMessage() == null || request.getMessage().isEmpty()) {
            SignalResponse response = new SignalResponse("Message cannot be empty", STATUS_ERROR);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        try {
            Optional<Signal> updatedSignal = signalService.updateSignal(id, request.getMessage());
            if (updatedSignal.isPresent()) {
                SignalResponse response = new SignalResponse("Signal updated successfully", STATUS_SUCCESS);
                return ResponseEntity.ok(response);
            } else {
                SignalResponse response = new SignalResponse(MSG_NOT_FOUND + id, STATUS_ERROR);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            SignalResponse response = new SignalResponse("Error updating signal: " + e.getMessage(), STATUS_ERROR);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete a signal by ID
     */
    @DeleteMapping("/signal/{id}")
    public ResponseEntity<SignalResponse> deleteSignal(@PathVariable Integer id) {
        try {
            boolean deleted = signalService.deleteSignal(id);
            if (deleted) {
                SignalResponse response = new SignalResponse("Signal deleted successfully", STATUS_SUCCESS);
                return ResponseEntity.ok(response);
            } else {
                SignalResponse response = new SignalResponse(MSG_NOT_FOUND + id, STATUS_ERROR);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            SignalResponse response = new SignalResponse("Error deleting signal: " + e.getMessage(), STATUS_ERROR);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}

