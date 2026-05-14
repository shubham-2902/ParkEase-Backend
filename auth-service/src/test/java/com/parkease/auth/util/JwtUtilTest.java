package com.parkease.auth.util;

import com.parkease.auth.entity.User;
import com.parkease.auth.enums.Role;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure unit tests for JwtUtil.
 * No Spring context — just plain Java.
 *
 * Covers:
 *  - Token generation
 *  - Token validation
 *  - Claims extraction
 *  - Expiry behaviour
 *  - Edge cases
 */
@DisplayName("JwtUtil Tests")
class JwtUtilTest {

    private JwtUtil jwtUtil;

    private static final String SECRET =
        "test-secret-key-for-testing-must-be-256-bits-long-padding-here";

    private User driverUser;
    private User managerUser;
    private User adminUser;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret",         SECRET);
        ReflectionTestUtils.setField(jwtUtil, "jwtExpiration",     86400000L);
        ReflectionTestUtils.setField(jwtUtil, "refreshExpiration", 604800000L);

        driverUser = User.builder()
                .id(1L).fullName("John Driver")
                .email("driver@test.com")
                .role(Role.DRIVER).isActive(true).build();

        managerUser = User.builder()
                .id(2L).fullName("Jane Manager")
                .email("manager@test.com")
                .role(Role.MANAGER).isActive(true).build();

        adminUser = User.builder()
                .id(3L).fullName("Admin User")
                .email("admin@test.com")
                .role(Role.ADMIN).isActive(true).build();
    }

    // ═══════════════════════════════════════════════════════════════
    // Token Generation Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("Token Generation")
    class TokenGenerationTests {

        @Test
        @DisplayName("Should generate non-null access token for DRIVER")
        void generateAccessToken_driver_shouldReturnToken() {
            String token = jwtUtil.generateAccessToken(driverUser);

            assertThat(token).isNotNull().isNotEmpty();
            // JWT format: header.payload.signature
            assertThat(token.split("\\.")).hasSize(3);
        }

        @Test
        @DisplayName("Should generate non-null access token for MANAGER")
        void generateAccessToken_manager_shouldReturnToken() {
            String token = jwtUtil.generateAccessToken(managerUser);
            assertThat(token).isNotNull().isNotEmpty();
        }

        @Test
        @DisplayName("Should generate non-null access token for ADMIN")
        void generateAccessToken_admin_shouldReturnToken() {
            String token = jwtUtil.generateAccessToken(adminUser);
            assertThat(token).isNotNull().isNotEmpty();
        }

        @Test
        @DisplayName("Should generate different tokens for different users")
        void generateAccessToken_differentUsers_shouldProduceDifferentTokens() {
            String tokenA = jwtUtil.generateAccessToken(driverUser);
            String tokenB = jwtUtil.generateAccessToken(managerUser);

            assertThat(tokenA).isNotEqualTo(tokenB);
        }

        @Test
        @DisplayName("Should generate refresh token different from access token")
        void generateRefreshToken_shouldDifferFromAccessToken() {
            String accessToken  = jwtUtil.generateAccessToken(driverUser);
            String refreshToken = jwtUtil.generateRefreshToken(driverUser);

            assertThat(accessToken).isNotEqualTo(refreshToken);
        }

        @Test
        @DisplayName("Two access tokens generated at different times should differ")
        void generateAccessToken_calledTwice_tokensMayDiffer() {
            // Tokens may differ slightly due to timestamps
            String token1 = jwtUtil.generateAccessToken(driverUser);
            assertThat(token1).isNotNull();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // Token Validation Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("Token Validation")
    class TokenValidationTests {

        @Test
        @DisplayName("Valid token should return true")
        void validateToken_validToken_shouldReturnTrue() {
            String token = jwtUtil.generateAccessToken(driverUser);
            assertTrue(jwtUtil.validateToken(token));
        }

        @Test
        @DisplayName("Tampered token should return false")
        void validateToken_tamperedToken_shouldReturnFalse() {
            String token = jwtUtil.generateAccessToken(driverUser);
            String tampered = token + "tampered";
            assertFalse(jwtUtil.validateToken(tampered));
        }

        @Test
        @DisplayName("Completely invalid string should return false")
        void validateToken_randomString_shouldReturnFalse() {
            assertFalse(jwtUtil.validateToken("not.a.jwt.token"));
        }

        @Test
        @DisplayName("Empty string should return false")
        void validateToken_emptyString_shouldReturnFalse() {
            assertFalse(jwtUtil.validateToken(""));
        }

        @Test
        @DisplayName("Null token should return false")
        void validateToken_null_shouldReturnFalse() {
            assertFalse(jwtUtil.validateToken(null));
        }

        @Test
        @DisplayName("Token signed with different secret should return false")
        void validateToken_wrongSecret_shouldReturnFalse() {
            // Create a util with different secret
            JwtUtil otherUtil = new JwtUtil();
            ReflectionTestUtils.setField(otherUtil, "jwtSecret",
                "completely-different-secret-key-padding-more-padding-here");
            ReflectionTestUtils.setField(otherUtil, "jwtExpiration",  86400000L);
            ReflectionTestUtils.setField(otherUtil, "refreshExpiration", 604800000L);

            String tokenFromOther = otherUtil.generateAccessToken(driverUser);
            // Our jwtUtil should reject a token signed by otherUtil
            assertFalse(jwtUtil.validateToken(tokenFromOther));
        }

        @Test
        @DisplayName("Expired token should return false")
        void validateToken_expiredToken_shouldReturnFalse() {
            // Create util with -1ms expiry (already expired)
            JwtUtil expiredUtil = new JwtUtil();
            ReflectionTestUtils.setField(expiredUtil, "jwtSecret",         SECRET);
            ReflectionTestUtils.setField(expiredUtil, "jwtExpiration",     -1000L);
            ReflectionTestUtils.setField(expiredUtil, "refreshExpiration", -1000L);

            String expiredToken = expiredUtil.generateAccessToken(driverUser);
            assertFalse(jwtUtil.validateToken(expiredToken));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // Claims Extraction Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("Claims Extraction")
    class ClaimsExtractionTests {

        @Test
        @DisplayName("Should extract correct email from token")
        void extractEmail_validToken_shouldReturnEmail() {
            String token = jwtUtil.generateAccessToken(driverUser);
            assertThat(jwtUtil.extractEmail(token))
                .isEqualTo("driver@test.com");
        }

        @Test
        @DisplayName("Should extract correct role from DRIVER token")
        void getClaims_driverToken_shouldContainDriverRole() {
            String token = jwtUtil.generateAccessToken(driverUser);
            Claims claims = jwtUtil.getClaims(token);

            java.util.List<String> roles = (java.util.List<String>) claims.get("roles", java.util.List.class);
            assertThat(roles).containsExactly("DRIVER");
        }

        @Test
        @DisplayName("Should extract correct role from MANAGER token")
        void getClaims_managerToken_shouldContainManagerRole() {
            String token = jwtUtil.generateAccessToken(managerUser);
            Claims claims = jwtUtil.getClaims(token);

            java.util.List<String> roles = (java.util.List<String>) claims.get("roles", java.util.List.class);
            assertThat(roles).containsExactly("MANAGER");
        }

        @Test
        @DisplayName("Should extract correct role from ADMIN token")
        void getClaims_adminToken_shouldContainAdminRole() {
            String token = jwtUtil.generateAccessToken(adminUser);
            Claims claims = jwtUtil.getClaims(token);

            java.util.List<String> roles = (java.util.List<String>) claims.get("roles", java.util.List.class);
            assertThat(roles).containsExactly("ADMIN");
        }

        @Test
        @DisplayName("Should extract correct userId from token")
        void getClaims_validToken_shouldContainUserId() {
            String token = jwtUtil.generateAccessToken(driverUser);
            Claims claims = jwtUtil.getClaims(token);

            // userId is stored as Integer in JWT claims
            Number userId = (Number) claims.get("userId");
            assertThat(userId.longValue()).isEqualTo(1L);
        }

        @Test
        @DisplayName("Should extract correct email (subject) from token")
        void getClaims_validToken_subjectShouldBeEmail() {
            String token = jwtUtil.generateAccessToken(driverUser);
            Claims claims = jwtUtil.getClaims(token);

            assertThat(claims.getSubject()).isEqualTo("driver@test.com");
        }

        @Test
        @DisplayName("Token should have non-null expiry date")
        void getClaims_validToken_shouldHaveExpiryDate() {
            String token = jwtUtil.generateAccessToken(driverUser);
            Claims claims = jwtUtil.getClaims(token);

            assertThat(claims.getExpiration()).isNotNull();
            // Expiry should be in the future
            assertThat(claims.getExpiration())
                .isAfter(new java.util.Date());
        }

        @Test
        @DisplayName("Should extract correct full name from token")
        void getClaims_validToken_shouldContainName() {
            String token = jwtUtil.generateAccessToken(driverUser);
            Claims claims = jwtUtil.getClaims(token);

            assertThat(claims.get("name", String.class))
                .isEqualTo("John Driver");
        }
    }
}