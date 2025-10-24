/**
 * Signal.java
 * 
 * JPA Entity representing the signals table in the database.
 * This entity maps to the 'signals' table and provides object-relational
 * mapping for signal records stored in MySQL.
 * 
 * Primary Purpose:
 * - Represents a signal record with id, message, and timestamp
 * - Provides automatic mapping between Java objects and database rows
 * - Enables JPA/Hibernate operations for CRUD functionality
 * - Auto-generates ID values and timestamps for new records
 * 
 * Database Schema:
 * - id: Auto-incrementing primary key
 * - message: VARCHAR(255) storing the signal message
 * - created_at: Timestamp automatically set on record creation
 */

package com.questgpt.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "signals")
public class Signal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 255)
    private String message;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    // Automatically set timestamp before persisting
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Constructors
    public Signal() {
    }

    public Signal(String message) {
        this.message = message;
    }

    // Getters and Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

