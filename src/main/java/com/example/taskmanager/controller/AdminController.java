package com.example.taskmanager.controller;

import com.example.taskmanager.dto.CreateUserRequest;
import com.example.taskmanager.dto.MessageResponse;
import com.example.taskmanager.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * AdminController handles admin-only endpoints.
 *
 * SecurityConfig ensures that ALL requests to /admin/** require ROLE_ADMIN.
 * This is "URL-based" security (configured in SecurityFilterChain).
 *
 * An alternative approach is "method-based" security using annotations:
 *   @PreAuthorize("hasRole('ADMIN')")
 * Both work; URL-based is more centralized, method-based is more granular.
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    /**
     * POST /admin/users → Create a new user with a specified role.
     *
     * Unlike /auth/register (which always creates ROLE_USER),
     * this endpoint lets admins create users with any role.
     *
     * Request body example:
     *   { "username": "newadmin", "password": "pass123", "role": "ADMIN" }
     */
    @PostMapping("/users")
    public ResponseEntity<?> createUser(@RequestBody CreateUserRequest request) {
        try {
            userService.createUser(request);
            return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new MessageResponse("User created successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity
                .badRequest()
                .body(new MessageResponse(e.getMessage()));
        }
    }
}
