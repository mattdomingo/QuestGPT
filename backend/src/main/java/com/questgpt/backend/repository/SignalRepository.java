/**
 * SignalRepository.java
 * 
 * Spring Data JPA Repository interface for Signal entity operations.
 * This interface provides automatic CRUD functionality by extending JpaRepository,
 * eliminating the need for manual SQL queries and boilerplate data access code.
 * 
 * Primary Purpose:
 * - Provides database access methods for Signal entities
 * - Automatically implements common CRUD operations (save, find, delete, etc.)
 * - Enables Spring Data JPA to generate query implementations at runtime
 * - Supports custom query methods through method naming conventions
 * 
 * Available Methods (inherited from JpaRepository):
 * - save(Signal) - Create or update a signal
 * - findById(Integer) - Find signal by ID
 * - findAll() - Retrieve all signals
 * - deleteById(Integer) - Delete signal by ID
 * - count() - Count total signals
 * - And many more...
 */

package com.questgpt.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.questgpt.backend.entity.Signal;

@Repository
public interface SignalRepository extends JpaRepository<Signal, Integer> {
    // JpaRepository provides all basic CRUD operations
    // Custom query methods can be added here if needed
}

