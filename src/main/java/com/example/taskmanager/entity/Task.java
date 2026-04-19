package com.example.taskmanager.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * The Task entity maps to the "tasks" table.
 *
 * RELATIONSHIP: Each Task belongs to one User (many-to-one).
 * - @ManyToOne → multiple tasks can belong to one user
 * - @JoinColumn(name = "owner_user_id") → creates a foreign key column
 *   in the "tasks" table pointing to the "users" table's id.
 *
 * WHY LocalDateTime?
 * - Java 8+ date/time API. Immutable, thread-safe, no timezone ambiguity
 *   (unlike java.util.Date which is mutable and messy).
 * - Hibernate maps it to a TIMESTAMP column in the DB.
 *
 * @PrePersist → a JPA lifecycle callback that runs just before the entity
 * is first saved (INSERT). We use it to auto-set createdAt.
 */
@Entity
@Table(name = "tasks")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private String description;

    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private User owner;

    // ========================
    // JPA LIFECYCLE CALLBACK
    // ========================

    /**
     * Called automatically by JPA before the first persist (INSERT).
     * This ensures createdAt is always set, even if the caller forgets.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // ========================
    // CONSTRUCTORS
    // ========================

    public Task() {}

    public Task(String title, String description, User owner) {
        this.title = title;
        this.description = description;
        this.owner = owner;
    }

    // ========================
    // GETTERS & SETTERS
    // ========================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
}
