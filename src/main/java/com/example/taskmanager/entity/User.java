package com.example.taskmanager.entity;

import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * The User entity maps to the "users" table in the database.
*/
@Entity
@Table(name = "users")
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;  // Always stored as a BCrypt hash, never plaintext!

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    // ========================
    // CONSTRUCTORS
    // ========================

    /** JPA requires a no-arg constructor (it uses reflection to create instances). */
    public User() {}

    public User(String username, String password, Role role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    // ========================
    // UserDetails METHODS
    // ========================
    // Spring Security calls these during authentication and authorization.

    /**
     * Returns the authorities (permissions) granted to the user.
     * Spring Security uses these to check @PreAuthorize, hasRole(), etc.
     *
     * SimpleGrantedAuthority wraps a role string like "ROLE_ADMIN".
     * When you write hasRole("ADMIN"), Spring auto-prepends "ROLE_".
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.name()));
    }

    @Override
    public String getPassword() { return password; }

    @Override
    public String getUsername() { return username; }

    /** All four methods below return true = account is active.
     *  In a real app you might add an "enabled" column and wire it here. */
    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return true; }

    // ========================
    // GETTERS & SETTERS
    // ========================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
