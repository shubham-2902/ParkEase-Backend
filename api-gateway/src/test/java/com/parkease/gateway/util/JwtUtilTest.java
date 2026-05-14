package com.parkease.gateway.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit Tests for JwtUtil
 */
class JwtUtilTest {

    private JwtUtil jwtUtil;

    private static final String SECRET =
        "parkease-super-secret-jwt-key-2026-must-be-at-least-256-bits-long";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret", SECRET);
    }

    private String generateToken(String subject, String role,
                                  Long userId, long expiryMs) {
        Key key = Keys.hmacShaKeyFor(SECRET.getBytes());
        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", java.util.List.of(role));
        claims.put("userId", userId);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiryMs))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    // ── SUCCESS: Valid token ───────────────────────────────────────
    @Test
    void validateToken_validToken_shouldReturnTrue() {
        String token = generateToken("driver@test.com", "DRIVER", 1L, 86400000L);
        assertTrue(jwtUtil.validateToken(token));
    }

    // ── FAILURE: Expired token ─────────────────────────────────────
    @Test
    void validateToken_expiredToken_shouldReturnFalse() {
        // Token expired 1 second ago
        String token = generateToken("driver@test.com", "DRIVER", 1L, -1000L);
        assertFalse(jwtUtil.validateToken(token));
    }

    // ── FAILURE: Tampered token ────────────────────────────────────
    @Test
    void validateToken_tamperedToken_shouldReturnFalse() {
        assertFalse(jwtUtil.validateToken("tampered.jwt.token"));
    }

    // ── SUCCESS: Extract username ──────────────────────────────────
    @Test
    void extractUsername_validToken_shouldReturnEmail() {
        String token = generateToken("driver@test.com", "DRIVER", 1L, 86400000L);
        assertEquals("driver@test.com", jwtUtil.extractUsername(token));
    }

    // ── SUCCESS: Extract role ──────────────────────────────────────
    @Test
    void extractRole_validToken_shouldReturnRole() {
        String token = generateToken("manager@test.com", "MANAGER", 2L, 86400000L);
        assertEquals("MANAGER", jwtUtil.extractRole(token));
    }

    // ── EDGE CASE: Null token ──────────────────────────────────────
    @Test
    void validateToken_nullToken_shouldReturnFalse() {
        assertFalse(jwtUtil.validateToken(null));
    }
}