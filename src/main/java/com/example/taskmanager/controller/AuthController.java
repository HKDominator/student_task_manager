package com.example.taskmanager.controller;

import com.example.taskmanager.dto.AuthResponse;
import com.example.taskmanager.dto.LoginRequest;
import com.example.taskmanager.dto.MessageResponse;
import com.example.taskmanager.dto.RegisterRequest;
import com.example.taskmanager.security.JwtUtil;
import com.example.taskmanager.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

/**
 * AuthController handles PUBLIC endpoints for authentication.
 *
 * @RestController = @Controller + @ResponseBody
 *   - @Controller: marks this as a Spring MVC controller
 *   - @ResponseBody: return values are serialized to JSON (not view names)
 *
 * @RequestMapping("/auth") → all endpoints in this class start with /auth
 *
 * AUTHENTICATION FLOW:
 *
 * REGISTRATION:
 *   Client → POST /auth/register {username, password}
 *   Server → creates user with BCrypt password → returns success message
 *
 * LOGIN:
 *   Client → POST /auth/login {username, password}
 *   Server → validates credentials → generates JWT → returns {token: "eyJ..."}
 *   Client → stores token → sends it in "Authorization: Bearer <token>" header
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthController(UserService userService,
                          AuthenticationManager authenticationManager,
                          JwtUtil jwtUtil) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    /**
     * POST /auth/register
     *
     * @RequestBody → tells Spring to deserialize the JSON request body
     * into a RegisterRequest object. Spring uses Jackson (JSON library) for this.
     *
     * ResponseEntity<> lets us control the HTTP status code.
     * HttpStatus.CREATED (201) → resource was successfully created.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        try {
            userService.register(request);
            return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new MessageResponse("User registered successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity
                .badRequest()
                .body(new MessageResponse(e.getMessage()));
        }
    }

    /**
     * POST /auth/login
     *
     * THE LOGIN FLOW STEP BY STEP:
     *
     * 1. We create a UsernamePasswordAuthenticationToken (unauthenticated)
     *    with the raw username and password from the request.
     *
     * 2. We pass it to authenticationManager.authenticate().
     *    Spring Security internally:
     *    a. Calls UserService.loadUserByUsername(username) to get the User
     *    b. Uses BCryptPasswordEncoder.matches(rawPassword, storedHash)
     *    c. If match → returns an authenticated Authentication object
     *    d. If no match → throws AuthenticationException
     *
     * 3. If successful, we extract the UserDetails from the authenticated token
     *    and generate a JWT.
     *
     * 4. We return the JWT to the client.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            // Step 1 & 2: Authenticate (throws if invalid credentials)
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    request.username(),
                    request.password()
                )
            );

            // Step 3: Generate JWT
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String token = jwtUtil.generateToken(userDetails);

            // Step 4: Return the JWT
            return ResponseEntity.ok(new AuthResponse(token));

        } catch (AuthenticationException e) {
            return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(new MessageResponse("Invalid username or password"));
        }
    }
}
