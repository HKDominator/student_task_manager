package com.example.taskmanager.security;

import com.example.taskmanager.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JwtAuthFilter runs ONCE for every incoming HTTP request.
 *
 * ═══════════════════════════════════════════════
 * THE FILTER CHAIN CONCEPT:
 * ═══════════════════════════════════════════════
 *
 * In Spring Security, HTTP requests pass through a CHAIN of filters:
 *
 *   HTTP Request → [CorsFilter] → [JwtAuthFilter] → [AuthorizationFilter] → Controller
 *
 * Each filter can:
 *   - Inspect/modify the request
 *   - Decide to block the request (don't call filterChain.doFilter())
 *   - Pass the request to the next filter (call filterChain.doFilter())
 *
 * OUR FILTER'S JOB:
 * 1. Check if the request has an "Authorization: Bearer <token>" header
 * 2. If yes → validate the JWT and set the authenticated user in SecurityContext
 * 3. If no → do nothing (the request continues unauthenticated)
 *
 * WHY OncePerRequestFilter?
 * In servlet containers, a request can pass through a filter multiple times
 * (e.g., on forwards/includes). OncePerRequestFilter guarantees exactly
 * one execution per request.
 *
 * SECURITY CONTEXT:
 * SecurityContextHolder is a thread-local storage that Spring Security uses
 * to know "who is the current authenticated user?". If we set it here,
 * all downstream code (controllers, @PreAuthorize checks) can access it.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserService userService;

    public JwtAuthFilter(JwtUtil jwtUtil, UserService userService) {
        this.jwtUtil = jwtUtil;
        this.userService = userService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        // ── STEP 1: Extract the Authorization header ──
        final String authHeader = request.getHeader("Authorization");

        // If no header, or header doesn't start with "Bearer ", skip this filter.
        // The request continues unauthenticated (might hit a public endpoint).
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // ── STEP 2: Extract the JWT (everything after "Bearer ") ──
        final String jwt = authHeader.substring(7);

        // ── STEP 3: Extract username from the JWT ──
        final String username;
        try {
            username = jwtUtil.extractUsername(jwt);
        } catch (Exception e) {
            // Invalid token (bad signature, malformed, etc.) → continue unauthenticated
            filterChain.doFilter(request, response);
            return;
        }

        // ── STEP 4: If we got a username AND no one is already authenticated ──
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            // Load full user details from the database
            UserDetails userDetails = userService.loadUserByUsername(username);

            // Validate: does the token match this user and is it not expired?
            if (jwtUtil.validateToken(jwt, userDetails)) {

                // ── STEP 5: Create an authentication token and set it ──
                // UsernamePasswordAuthenticationToken is Spring's standard way
                // to represent "this user is authenticated with these roles".
                UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(
                        userDetails,               // principal (the user)
                        null,                       // credentials (null = already verified)
                        userDetails.getAuthorities() // roles/permissions
                    );

                // Attach request details (IP address, session ID) for audit logging
                authToken.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
                );

                // SET the authentication in the SecurityContext.
                // From this point on, the request is "authenticated" and
                // Spring Security knows who the user is.
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        // ── STEP 6: Continue to the next filter / controller ──
        filterChain.doFilter(request, response);
    }
}
