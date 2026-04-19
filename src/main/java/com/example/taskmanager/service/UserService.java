package com.example.taskmanager.service;

import com.example.taskmanager.dto.CreateUserRequest;
import com.example.taskmanager.dto.RegisterRequest;
import com.example.taskmanager.entity.Role;
import com.example.taskmanager.entity.User;
import com.example.taskmanager.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * UserService is the business logic layer for user operations.
 *
 * KEY RESPONSIBILITIES:
 * 1. User registration (public) — always creates ROLE_USER
 * 2. Admin user creation — can specify any role
 * 3. Loading users for Spring Security (authentication)
 *
 * IMPLEMENTS UserDetailsService:
 * Spring Security calls loadUserByUsername() during authentication.
 * When a login request comes in, Spring Security:
 *   1. Calls loadUserByUsername(username)
 *   2. Gets back a UserDetails object (our User entity)
 *   3. Compares the provided password with the stored BCrypt hash
 *   4. If match → authentication succeeds
 *
 * @Service → marks this as a Spring-managed bean (singleton by default).
 * Spring auto-creates one instance and injects it wherever needed.
 *
 * CONSTRUCTOR INJECTION:
 * The constructor parameters (UserRepository, PasswordEncoder) are automatically
 * resolved by Spring's dependency injection. No @Autowired needed when there's
 * only one constructor (Spring 4.3+).
 */
@Service
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Public registration — always assigns ROLE_USER.
     * We don't let random users register as admins!
     */
    public User register(RegisterRequest request) {
        // Validate: no duplicate usernames
        if (userRepository.existsByUsername(request.username())) {
            throw new RuntimeException("Username already exists");
        }

        User user = new User(
            request.username(),
            passwordEncoder.encode(request.password()),  // BCrypt hash!
            Role.ROLE_USER
        );

        return userRepository.save(user);
    }

    /**
     * Admin-only user creation — allows specifying the role.
     * The controller ensures only ROLE_ADMIN can call this.
     */
    public User createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new RuntimeException("Username already exists");
        }

        // Parse the role string from the request.
        // Accepts both "ADMIN" and "ROLE_ADMIN" formats.
        Role role;
        try {
            String roleStr = request.role().toUpperCase();
            if (!roleStr.startsWith("ROLE_")) {
                roleStr = "ROLE_" + roleStr;
            }
            role = Role.valueOf(roleStr);
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid role: " + request.role());
        }

        User user = new User(
            request.username(),
            passwordEncoder.encode(request.password()),
            role
        );

        return userRepository.save(user);
    }

    /**
     * Called by Spring Security during authentication.
     *
     * This is the bridge between YOUR database and Spring Security's auth system.
     * Without this, Spring wouldn't know how to look up users.
     *
     * @throws UsernameNotFoundException if user not found (Spring Security
     *         converts this to a 401/403 response automatically)
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }
}
