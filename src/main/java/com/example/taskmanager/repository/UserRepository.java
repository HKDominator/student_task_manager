package com.example.taskmanager.repository;

import com.example.taskmanager.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA Repository for User entities.
 *
 * HOW THIS WORKS:
 * By extending JpaRepository<User, Long>, Spring auto-generates an implementation
 * at runtime (via a proxy) that provides all standard CRUD methods:
 *   - save(entity), findById(id), findAll(), deleteById(id), count(), etc.
 *
 * The generic parameters are: <EntityType, PrimaryKeyType>
 *
 * CUSTOM QUERY METHODS:
 * Spring Data uses "query derivation" — it parses the method name and generates
 * the SQL/JPQL for you:
 *   - findByUsername(String username) → SELECT * FROM users WHERE username = ?
 *   - existsByUsername(String username) → SELECT COUNT(*) > 0 FROM users WHERE username = ?
 *
 * Optional<User> is used because the user might not exist (no NullPointerException risk).
 *
 * NOTE: No @Repository annotation is needed — Spring auto-detects interfaces
 * extending JpaRepository during component scanning.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /** Find a user by their username. Used during login/authentication. */
    Optional<User> findByUsername(String username);

    /** Check if a username is already taken. Used during registration. */
    boolean existsByUsername(String username);
}
