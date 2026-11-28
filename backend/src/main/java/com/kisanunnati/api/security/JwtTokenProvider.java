
package com.kisanunnati.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT utility component for token generation and validation.
 */
@Component
public class JwtTokenProvider {

    /*
     * Development fallback only.
     * Configure a strong secret through app.jwt.secret for real deployments.
     * HS512 requires a key of at least 64 bytes.
     */
    @Value("${app.jwt.secret:KisanUnnatiNexus-Development-Only-Secret-Key-Change-This-64-Bytes-Minimum!}")
    private String jwtSecret;

    @Value("${app.jwt.expiration:86400000}")
    private long jwtExpirationMs;

    @Value("${app.jwt.refresh-expiration:604800000}")
    private long refreshTokenExpirationMs;

    /**
     * Returns the signing key used to sign and verify JWTs.
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length < 64) {
            throw new IllegalStateException(
                "The JWT secret must contain at least 64 bytes for HS512."
            );
        }

        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Generates an access token for a user.
     */
    public String generateToken(Long userId, String role) {
        return buildToken(userId, role, jwtExpirationMs);
    }

    /**
     * Generates a refresh token.
     */
    public String generateRefreshToken(Long userId) {
        return buildToken(userId, "REFRESH", refreshTokenExpirationMs);
    }

    /**
     * Builds and signs a JWT.
     */
    private String buildToken(Long userId, String role, long expirationMs) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null.");
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("User role cannot be empty.");
        }

        if (expirationMs <= 0) {
            throw new IllegalStateException(
                "JWT expiration must be greater than zero."
            );
        }

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
            .subject(userId.toString())
            .claim("role", role)
            .issuedAt(now)
            .expiration(expiryDate)
            .signWith(getSigningKey(), SignatureAlgorithm.HS512)
            .compact();
    }

    /**
     * Extracts the user ID from a verified token.
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = getAllClaimsFromToken(token);
        return Long.parseLong(claims.getSubject());
    }

    /**
     * Extracts the role from a verified token.
     */
    public String getRoleFromToken(String token) {
        Claims claims = getAllClaimsFromToken(token);
        return claims.get("role", String.class);
    }

    /**
     * Validates the token signature and expiration.
     */
    public boolean validateToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }

        try {
            getAllClaimsFromToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Checks whether the token has expired.
     */
    public boolean isTokenExpired(String token) {
        Claims claims = getAllClaimsFromToken(token);
        Date expiration = claims.getExpiration();

        return expiration == null || expiration.before(new Date());
    }

    /**
     * Parses a signed JWT and returns its claims.
     * JJWT 0.12.3 API.
     */
    private Claims getAllClaimsFromToken(String token) {
        return Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
