package com.example.taskmanager.config;

import com.example.taskmanager.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * SecurityConfig is the CENTRAL SECURITY CONFIGURATION of the application.
 *
 * ═══════════════════════════════════════════════
 * SPRING SECURITY ARCHITECTURE OVERVIEW:
 * ═══════════════════════════════════════════════
 *
 * Spring Security works as a filter chain between the client and your controllers:
 *
 *   Client → [Security Filter Chain] → Controller
 *
 * The SecurityFilterChain defines:
 * 1. WHICH endpoints are public vs protected
 * 2. WHICH roles can access which endpoints
 * 3. HOW authentication works (JWT, sessions, etc.)
 * 4. WHAT to do when authentication fails
 *
 * @Configuration → marks this as a Spring configuration class (produces beans)
 * @EnableWebSecurity → activates Spring Security's web security support
 *
 * @Bean → methods annotated with @Bean return objects that Spring manages.
 * Spring calls these methods once at startup and stores the return values
 * in its IoC (Inversion of Control) container for dependency injection.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    /**
     * The SecurityFilterChain bean defines ALL security rules.
     *
     * WHAT EACH LINE DOES (in order):
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // ── CSRF Protection ──
            // Disabled because we use JWT (stateless). CSRF attacks exploit
            // cookies, but JWT is sent in the Authorization header, not cookies.
            // If you were using sessions+cookies, you'd KEEP CSRF enabled.
            .csrf(csrf -> csrf.disable())

            // ── Allow H2 Console frames ──
            // H2 console uses iframes; by default Spring Security blocks them.
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))

            // ── Authorization Rules ──
            // These are evaluated IN ORDER — first match wins.
            .authorizeHttpRequests(auth -> auth
                // Public endpoints: anyone can access (no token needed)
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers("/h2-console/**").permitAll()

                // Admin-only endpoints
                .requestMatchers(HttpMethod.GET, "/tasks").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/tasks/**").hasRole("ADMIN")
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // User endpoints (ROLE_USER or ROLE_ADMIN)
                .requestMatchers("/tasks/**").authenticated()

                // Everything else requires authentication
                .anyRequest().authenticated()
            )

            // ── Session Management ──
            // STATELESS = don't create HTTP sessions. Every request must
            // carry its own authentication (the JWT in the Authorization header).
            // This is what makes our API truly RESTful and scalable.
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // ── Register our JWT filter ──
            // Insert our JwtAuthFilter BEFORE Spring's default
            // UsernamePasswordAuthenticationFilter.
            // This way, by the time Spring's auth filter runs,
            // the SecurityContext is already populated with the JWT user.
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
