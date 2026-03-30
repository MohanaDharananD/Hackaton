package com.retail.ordering.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Utility class for JWT token operations: generation, validation, and claims extraction.
 *
 * <p>Uses HMAC-SHA256 (HS256) signing. The secret key is read from
 * {@code application.properties} and must be at least 256 bits (32 bytes) when
 * decoded from hex.</p>
 */
@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration.ms}")
    private long jwtExpirationMs;

    // ------------------------------------------------------------------ //
    //  Token Generation
    // ------------------------------------------------------------------ //

    /**
     * Generates a JWT token for the authenticated user.
     *
     * @param userDetails Spring Security user details
     * @return signed JWT string
     */
    public String generateToken(UserDetails userDetails) {
        return generateToken(new HashMap<>(), userDetails);
    }

    /**
     * Generates a JWT token with additional claims.
     *
     * @param extraClaims additional payload claims (e.g. roles, userId)
     * @param userDetails Spring Security user details
     * @return signed JWT string
     */
    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return Jwts.builder()
                .claims(extraClaims)
                .subject(userDetails.getUsername())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
                .signWith(getSigningKey())   // jjwt 0.12: algorithm inferred from key type
                .compact();
    }

    // ------------------------------------------------------------------ //
    //  Token Validation
    // ------------------------------------------------------------------ //

    /**
     * Validates a JWT token against the provided UserDetails.
     *
     * @param token       the JWT string to validate
     * @param userDetails the user details to match against
     * @return {@code true} if the token is valid and not expired
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    // ------------------------------------------------------------------ //
    //  Claims Extraction
    // ------------------------------------------------------------------ //

    /**
     * Extracts the username (subject) from a JWT.
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extracts the expiration date from a JWT.
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Generic claim extractor using a resolver function.
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // ------------------------------------------------------------------ //
    //  Key Helper
    // ------------------------------------------------------------------ //

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Returns the configured token validity duration in milliseconds.
     */
    public long getJwtExpirationMs() {
        return jwtExpirationMs;
    }
}
