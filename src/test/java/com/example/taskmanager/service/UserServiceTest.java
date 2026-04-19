package com.example.taskmanager.service;

import com.example.taskmanager.dto.CreateUserRequest;
import com.example.taskmanager.dto.RegisterRequest;
import com.example.taskmanager.entity.Role;
import com.example.taskmanager.entity.User;
import com.example.taskmanager.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for UserService.
 *
 * NEW MOCKITO CONCEPT — ArgumentCaptor:
 *   Captures the actual argument passed to a mock method so you can inspect it.
 *   Useful when you can't predict the exact object (e.g., a new User built internally).
 *
 *   ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
 *   verify(repo).save(captor.capture());
 *   User savedUser = captor.getValue();  // the actual User that was passed to save()
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    // ──────────────────────────────────────────────
    // TEST: Registration
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("register should create user with ROLE_USER and encoded password")
    void register_Success() {
        // ARRANGE
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("rawpass")).thenReturn("$2a$10$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            // Return the same user that was passed to save() (simulates DB save)
            User u = invocation.getArgument(0);
            u.setId(1L);
            return u;
        });

        RegisterRequest request = new RegisterRequest("alice", "rawpass");

        // ACT
        User result = userService.register(request);

        // ASSERT
        assertNotNull(result);
        assertEquals(1L, result.getId());

        // Use ArgumentCaptor to inspect what was actually saved
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User savedUser = captor.getValue();

        assertEquals("alice", savedUser.getUsername());
        assertEquals("$2a$10$encoded", savedUser.getPassword()); // BCrypt hash, not raw!
        assertEquals(Role.ROLE_USER, savedUser.getRole());         // Always ROLE_USER

        // Verify password was encoded
        verify(passwordEncoder).encode("rawpass");
    }

    @Test
    @DisplayName("register should throw when username already exists")
    void register_DuplicateUsername_ShouldThrow() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        RegisterRequest request = new RegisterRequest("alice", "pass");

        RuntimeException ex = assertThrows(
            RuntimeException.class,
            () -> userService.register(request)
        );

        assertEquals("Username already exists", ex.getMessage());

        // save() should NEVER be called if username exists
        verify(userRepository, never()).save(any());
    }

    // ──────────────────────────────────────────────
    // TEST: Admin user creation
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("createUser should create user with specified role")
    void createUser_AdminRole_ShouldWork() {
        when(userRepository.existsByUsername("newadmin")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateUserRequest request = new CreateUserRequest("newadmin", "pass", "ADMIN");

        User result = userService.createUser(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        assertEquals(Role.ROLE_ADMIN, captor.getValue().getRole());
    }

    @Test
    @DisplayName("createUser should accept ROLE_ prefix format")
    void createUser_WithRolePrefix_ShouldWork() {
        when(userRepository.existsByUsername("bob")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateUserRequest request = new CreateUserRequest("bob", "pass", "ROLE_USER");
        userService.createUser(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(Role.ROLE_USER, captor.getValue().getRole());
    }

    @Test
    @DisplayName("createUser should throw on invalid role")
    void createUser_InvalidRole_ShouldThrow() {
        when(userRepository.existsByUsername("bob")).thenReturn(false);

        CreateUserRequest request = new CreateUserRequest("bob", "pass", "SUPERADMIN");

        assertThrows(RuntimeException.class, () -> userService.createUser(request));
    }

    // ──────────────────────────────────────────────
    // TEST: loadUserByUsername (Spring Security)
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("loadUserByUsername should return user when found")
    void loadUserByUsername_Found() {
        User user = new User("alice", "hash", Role.ROLE_USER);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        UserDetails result = userService.loadUserByUsername("alice");

        assertEquals("alice", result.getUsername());
        assertTrue(result.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
    }

    @Test
    @DisplayName("loadUserByUsername should throw when user not found")
    void loadUserByUsername_NotFound_ShouldThrow() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(
            UsernameNotFoundException.class,
            () -> userService.loadUserByUsername("ghost")
        );
    }
}
