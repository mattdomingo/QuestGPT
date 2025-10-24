/**
 * SignalService.java
 * 
 * Service layer for Signal entity business logic and database operations.
 * This service acts as an intermediary between the controller and repository layers,
 * encapsulating business logic and providing a clean API for signal operations.
 * 
 * Primary Purpose:
 * - Implements business logic for signal management
 * - Provides CRUD operations for signals with proper error handling
 * - Maintains separation of concerns between controller and data access layers
 * - Handles exceptions and converts them to meaningful responses
 * 
 * Available Operations:
 * - Create new signals
 * - Retrieve all signals or specific signal by ID
 * - Update existing signals
 * - Delete signals
 */

package com.questgpt.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.questgpt.backend.entity.Signal;
import com.questgpt.backend.repository.SignalRepository;

@Service
public class SignalService {

    private final SignalRepository signalRepository;

    @Autowired
    public SignalService(SignalRepository signalRepository) {
        this.signalRepository = signalRepository; //inject repository
    }

    /**
     * Create a new signal
     * @param message The message content
     * @return The created signal with generated ID and timestamp
     */
    public Signal createSignal(String message) {
        Signal signal = new Signal(message);
        return signalRepository.save(signal);
    }

    /**
     * Retrieve all signals from the database
     * @return List of all signals
     */
    public List<Signal> getAllSignals() {
        return signalRepository.findAll(); //return all signals, calls repository
    }

    /**
     * Retrieve a specific signal by ID
     * @param id The signal ID
     * @return Optional containing the signal if found
     */
    public Optional<Signal> getSignalById(Integer id) {
        return signalRepository.findById(id);
    }

    /**
     * Update an existing signal
     * @param id The signal ID to update
     * @param message The new message content
     * @return Optional containing the updated signal if found
     */
    public Optional<Signal> updateSignal(Integer id, String message) {
        Optional<Signal> existingSignal = signalRepository.findById(id);
        if (existingSignal.isPresent()) {
            Signal signal = existingSignal.get();
            signal.setMessage(message);
            return Optional.of(signalRepository.save(signal));
        }
        return Optional.empty();
    }

    /**
     * Delete a signal by ID
     * @param id The signal ID to delete
     * @return true if signal was deleted, false if not found
     */
    public boolean deleteSignal(Integer id) {
        if (signalRepository.existsById(id)) {
            signalRepository.deleteById(id);
            return true;
        }
        return false;
    }
}

