package com.example.taskmanager.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JwtUtil handles all JWT (JSON Web Token) operations.
 *
 * ═══════════════════════════════════════════════
 * HOW JWT AUTHENTICATION WORKS (step by step):
 * ═══════════════════════════════════════════════
 *
 * 1. User sends POST /auth/login with {username, password}
 * 2. Server validates credentials against the database
 * 3. Server generates a JWT containing the username + expiration
 * 4. Server signs the JWT with a secret key (HMAC-SHA256)
 * 5. Server returns the signed JWT to the client
 * 6. Client stores the JWT (localStorage, cookie, etc.)
 * 7. For every subsequent request, client sends: Authorization: Bearer <token>
 * 8. Server validates the signature and extracts the username
 * 9. If valid → request proceeds. If invalid/expired → 401/403.
 *
 * WHY JWT OVER SESSIONS?
 * - Stateless: server doesn't need to store session data in memory
 * - Scalable: works across multiple server instances (no session sharing)
 * - Mobile-friendly: no cookies needed
 * - Self-contained: the token carries all needed info
 *
 * JWT STRUCTURE (3 parts separated by dots):
 *   HEADER.PAYLOAD.SIGNATURE
 *   - Header:    {"alg":"HS256","typ":"JWT"} (base64-encoded)
 *   - Payload:   {"sub":"john","iat":1234,"exp":5678} (base64-encoded)
 *   - Signature: HMACSHA256(header + "." + payload, secretKey)
 *
 * The signature proves the token wasn't tampered with. If anyone changes
 * the payload (e.g., changing username), the signature won't match.
 *
 * @Component → Spring manages this as a singleton bean.
 * @Value → injects values from application.properties at startup.
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expiration;

    /**
     * Constructor: creates the signing key from the configured secret.
     *
     * @Value("${jwt.secret}") reads "jwt.secret" from application.properties.
     * Keys.hmacShaKeyFor() creates a HMAC-SHA key from the secret bytes.
     * The secret must be at least 256 bits (32 bytes) for HS256.
     */
    public JwtUtil(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expiration) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = expiration;
    }

    /**
     * Generate a JWT for the given user.
     *
     * Claims explained:
     * - subject (sub): the username — the main identifier in the token
     * - issuedAt (iat): when the token was created
     * - expiration (exp): when the token becomes invalid
     * - signWith(key): signs everything with our secret key
     * - compact(): serializes the JWT to its compact String form
     */
    public String generateToken(UserDetails userDetails) {
        return Jwts.builder()
            .subject(userDetails.getUsername())
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + expiration))
            .signWith(key)
            .compact();
    }

    /**
     * Extract the username from a JWT.
     *
     * parseSignedClaims() does TWO things:
     * 1. Verifies the signature (throws if tampered with)
     * 2. Parses the payload and returns the claims
     */
    public String extractUsername(String token) {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload()
            .getSubject();
    }

    /**
     * Validate a JWT:
     * 1. Check that the username in the token matches the UserDetails
     * 2. Check that the token hasn't expired
     *
     * If the signature is invalid, parseSignedClaims() throws JwtException
     * before we even reach this point.
     */
    public boolean validateToken(String token, UserDetails userDetails) {
        try {
            final String username = extractUsername(token);
            return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /** Check if the token's expiration date is in the past. */
    private boolean isTokenExpired(String token) {
        Date expiration = Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload()
            .getExpiration();
        return expiration.before(new Date());
    }
}
