package com.parkease.auth.controller;

import com.parkease.auth.dto.request.*;
import com.parkease.auth.dto.response.*;
import com.parkease.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Auth REST Controller
 *
 * Base URL: /api/v1/auth
 *
 * Public  : POST /register, POST /login, POST /refresh
 * Protected: GET /profile, PUT /profile, PUT /password, DELETE /deactivate
 *
 * Google OAuth2 is handled by Spring Security automatically at:
 *   GET /oauth2/authorize/google  ← Initiate Google login
 *   GET /login/oauth2/code/google ← Google callback (handled internally)
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "User registration, login, and profile")
public class AuthController {

    private static final Logger logger =
        LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    // ── POST /register ────────────────────────────────────────────
    @PostMapping("/register")
    @Operation(summary = "Register a new user",
               description = "Registers DRIVER, MANAGER, or ADMIN")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {
        logger.info("Register request for: {}", request.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(request));
    }

    // ── POST /login ───────────────────────────────────────────────
    @PostMapping("/login")
    @Operation(summary = "Login with email and password")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {
        logger.info("Login request for: {}", request.getEmail());
        return ResponseEntity.ok(authService.login(request));
    }

    // ── POST /refresh ─────────────────────────────────────────────
    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token using refresh token")
    public ResponseEntity<AuthResponse> refresh(
            @RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        return ResponseEntity.ok(authService.refreshToken(refreshToken));
    }

    // ── POST /forgot-password ──────────────────────────────────────
    @PostMapping("/forgot-password")
    @Operation(summary = "Request password reset email")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(Map.of("message", "Password reset email sent"));
    }

    // ── POST /reset-password ───────────────────────────────────────
    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using token")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", "Password has been reset successfully"));
    }

    // ── GET /profile ──────────────────────────────────────────────
    @GetMapping("/profile")
    @Operation(summary = "Get current user profile",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<UserResponse> getProfile(
            @RequestHeader("X-User-Id") Long userId) {
        // userId is injected by the API Gateway from JWT
        return ResponseEntity.ok(authService.getUserById(userId));
    }

    // ── PUT /profile ──────────────────────────────────────────────
    @PutMapping("/profile")
    @Operation(summary = "Update profile",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<UserResponse> updateProfile(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(authService.updateProfile(userId, request));
    }

    // ── PUT /password ─────────────────────────────────────────────
    @PutMapping("/password")
    @Operation(summary = "Change password",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, String>> changePassword(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(userId, request);
        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }

    // ── DELETE /deactivate ────────────────────────────────────────
    @DeleteMapping("/deactivate")
    @Operation(summary = "Deactivate account",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, String>> deactivate(
            @RequestHeader("X-User-Id") Long userId) {
        authService.deactivateAccount(userId);
        return ResponseEntity.ok(Map.of("message", "Account deactivated successfully"));
    }

    // ── POST /validate ────────────────────────────────────────────
    @PostMapping("/validate")
    @Operation(summary = "Validate JWT token (used internally by gateway)")
    public ResponseEntity<Map<String, Boolean>> validateToken(
            @RequestBody Map<String, String> body) {
        boolean valid = authService.validateToken(body.get("token"));
        return ResponseEntity.ok(Map.of("valid", valid));
    }

    // ── GET /google ───────────────────────────────────────────────
    @GetMapping("/google")
    @Operation(summary = "Initiate Google OAuth2 login",
               description = "Redirects browser to Google consent screen")
    public ResponseEntity<Map<String, String>> googleLogin() {
        // Actual OAuth2 flow is at /oauth2/authorize/google
        // This is just a helper to tell clients the correct URL
        return ResponseEntity.ok(Map.of(
            "loginUrl", "/oauth2/authorize/google",
            "description", "Visit this URL in a browser to initiate Google login"
        ));
    }

    @GetMapping("/users/all")
    @Operation(summary = "Admin: Get all users",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(authService.getAllUsers());
    }

    // ── GET /users/{userId} ────────────────────────────────────────
    @GetMapping("/users/{userId}")
    @Operation(summary = "Get user by ID (Internal/Admin use)")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long userId) {
        return ResponseEntity.ok(authService.getUserById(userId));
    }

    // ── Admin: PUT /users/{userId}/suspend ─────────────────────────
    @PutMapping("/users/{userId}/suspend")
    @Operation(summary = "Admin: Suspend user",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, String>> suspendUser(@PathVariable Long userId) {
        authService.suspendUser(userId);
        return ResponseEntity.ok(Map.of("message", "User suspended"));
    }

    // ── Admin: PUT /users/{userId}/activate ────────────────────────
    @PutMapping("/users/{userId}/activate")
    @Operation(summary = "Admin: Activate user",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, String>> activateUser(@PathVariable Long userId) {
        authService.activateUser(userId);
        return ResponseEntity.ok(Map.of("message", "User activated"));
    }

    // ── Admin: DELETE /users/{userId} ───────────────────────────────
    @DeleteMapping("/users/{userId}")
    @Operation(summary = "Admin: Delete user",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable Long userId) {
        authService.deleteUser(userId);
        return ResponseEntity.ok(Map.of("message", "User deleted"));
    }
}