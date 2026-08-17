package com.knowsphere.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.function.Function;

@Service
public class JwtService {

    /*
     * JWT secret from application.properties.
     *
     * IMPORTANT:
     * The secret should be at least 32 characters long
     * for HS256.
     */
    @Value("${jwt.secret}")
    private String jwtSecret;

    /*
     * Token lifetime.
     *
     * Default = 24 hours.
     *
     * You can override this in application.properties:
     *
     * jwt.expiration=86400000
     */
    @Value("${jwt.expiration:86400000}")
    private long jwtExpiration;

    // =========================================================
    // SIGNING KEY
    // =========================================================

    private SecretKey getSigningKey() {

        if (jwtSecret == null || jwtSecret.isBlank()) {

            throw new IllegalStateException(
                    "JWT secret is not configured"
            );
        }

        if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {

            throw new IllegalStateException(
                    "JWT secret must be at least 32 characters long"
            );
        }

        return Keys.hmacShaKeyFor(
                jwtSecret.getBytes(StandardCharsets.UTF_8)
        );
    }

    // =========================================================
    // GENERATE TOKEN
    // =========================================================

    public String generateToken(String email) {

        if (email == null || email.isBlank()) {

            throw new IllegalArgumentException(
                    "Email cannot be empty"
            );
        }

        Date now = new Date();

        Date expiration =
                new Date(
                        now.getTime() + jwtExpiration
                );

        return Jwts.builder()
                .subject(email)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(getSigningKey())
                .compact();
    }

    // =========================================================
    // EXTRACT USERNAME / EMAIL
    // =========================================================

    public String extractUsername(String token) {

        return extractClaim(
                token,
                Claims::getSubject
        );
    }

    // =========================================================
    // EXTRACT ANY CLAIM
    // =========================================================

    public <T> T extractClaim(
            String token,
            Function<Claims, T> claimsResolver) {

        Claims claims = extractAllClaims(token);

        return claimsResolver.apply(claims);
    }

    // =========================================================
    // EXTRACT ALL CLAIMS
    // =========================================================

    private Claims extractAllClaims(String token) {

        if (token == null || token.isBlank()) {

            throw new IllegalArgumentException(
                    "JWT token cannot be empty"
            );
        }

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // =========================================================
    // VALIDATE TOKEN
    // =========================================================

    public boolean isTokenValid(
            String token,
            UserDetails userDetails) {

        if (token == null
                || token.isBlank()
                || userDetails == null) {

            return false;
        }

        try {

            String username =
                    extractUsername(token);

            return username != null
                    && username.equals(
                    userDetails.getUsername()
            )
                    && !isTokenExpired(token);

        } catch (Exception e) {

            /*
             * Invalid signature, malformed token,
             * expired token, etc.
             */
            return false;
        }
    }

    // =========================================================
    // CHECK EXPIRATION
    // =========================================================

    private boolean isTokenExpired(String token) {

        Date expiration =
                extractClaim(
                        token,
                        Claims::getExpiration
                );

        return expiration == null
                || expiration.before(new Date());
    }
}