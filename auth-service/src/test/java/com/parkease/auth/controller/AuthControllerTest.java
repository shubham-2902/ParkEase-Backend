package com.parkease.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkease.auth.controller.AuthController;
import com.parkease.auth.dto.request.*;
import com.parkease.auth.dto.response.*;
import com.parkease.auth.enums.Role;
import com.parkease.auth.exception.*;
import com.parkease.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Controller layer tests using @WebMvcTest.
 *
 * @WebMvcTest:
 *  - Loads only the web layer (Controller, Filters, Security)
 *  - Does NOT load Services or Repositories
 *  - Uses MockMvc to fire HTTP requests
 *  - All services are mocked with @MockBean
 *
 * Tests every endpoint for:
 *  - Correct HTTP status codes
 *  - Correct JSON response structure
 *  - Validation error responses
 *  - Security (public vs protected)
 */
@WebMvcTest(AuthController.class)
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)

@DisplayName("AuthController Tests")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    private AuthResponse mockAuthResponse;
    private UserResponse mockUserResponse;

    @BeforeEach
    void setUp() {
        mockUserResponse = UserResponse.builder()
                .id(1L)
                .fullName("John Driver")
                .email("driver@test.com")
                .role(Role.DRIVER)
                .isActive(true)
                .provider("local")
                .createdAt(LocalDateTime.now())
                .build();

        mockAuthResponse = AuthResponse.builder()
                .accessToken("mock-access-token")
                .refreshToken("mock-refresh-token")
                .tokenType("Bearer")
                .expiresIn(86400000L)
                .user(mockUserResponse)
                .build();
    }

    // ═══════════════════════════════════════════════════════════════
    // POST /api/v1/auth/register
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /register")
    class RegisterEndpointTests {

        private RegisterRequest validRequest() {
            RegisterRequest req = new RegisterRequest();
            req.setFullName("John Driver");
            req.setEmail("driver@test.com");
            req.setPassword("Password@123");
            req.setPhone("9876543210");
            req.setRole(Role.DRIVER);
            return req;
        }

        @Test
        @DisplayName("SUCCESS: Valid request → 201 Created with AuthResponse")
        void register_validRequest_shouldReturn201() throws Exception {
            when(authService.register(any(RegisterRequest.class)))
                .thenReturn(mockAuthResponse);

            mockMvc.perform(post("/api/v1/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("mock-access-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("driver@test.com"))
                .andExpect(jsonPath("$.user.role").value("DRIVER"));
        }

        @Test
        @DisplayName("FAILURE: Blank email → 400 Bad Request")
        void register_blankEmail_shouldReturn400() throws Exception {
            RegisterRequest req = validRequest();
            req.setEmail("");

            mockMvc.perform(post("/api/v1/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
        }

        @Test
        @DisplayName("FAILURE: Invalid email format → 400 Bad Request")
        void register_invalidEmail_shouldReturn400() throws Exception {
            RegisterRequest req = validRequest();
            req.setEmail("not-an-email");

            mockMvc.perform(post("/api/v1/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
        }

        @Test
        @DisplayName("FAILURE: Weak password → 400 Bad Request")
        void register_weakPassword_shouldReturn400() throws Exception {
            RegisterRequest req = validRequest();
            req.setPassword("weak");    // Too short, no uppercase/digit

            mockMvc.perform(post("/api/v1/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        }

        @Test
        @DisplayName("FAILURE: Blank full name → 400 Bad Request")
        void register_blankFullName_shouldReturn400() throws Exception {
            RegisterRequest req = validRequest();
            req.setFullName("");

            mockMvc.perform(post("/api/v1/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
        }

        @Test
        @DisplayName("FAILURE: Duplicate email → 409 Conflict")
        void register_duplicateEmail_shouldReturn409() throws Exception {
            when(authService.register(any())).thenThrow(
                new UserAlreadyExistsException("Email already registered")
            );

            mockMvc.perform(post("/api/v1/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                    .value("Email already registered"));
        }

        @Test
        @DisplayName("FAILURE: Null role → 400 Bad Request")
        void register_nullRole_shouldReturn400() throws Exception {
            RegisterRequest req = validRequest();
            req.setRole(null);

            mockMvc.perform(post("/api/v1/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.role").exists());
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // POST /api/v1/auth/login
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /login")
    class LoginEndpointTests {

        private LoginRequest validRequest() {
            LoginRequest req = new LoginRequest();
            req.setEmail("driver@test.com");
            req.setPassword("Password@123");
            return req;
        }

        @Test
        @DisplayName("SUCCESS: Valid credentials → 200 OK with tokens")
        void login_validCredentials_shouldReturn200() throws Exception {
            when(authService.login(any(LoginRequest.class)))
                .thenReturn(mockAuthResponse);

            mockMvc.perform(post("/api/v1/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("mock-access-token"))
                .andExpect(jsonPath("$.refreshToken").value("mock-refresh-token"))
                .andExpect(jsonPath("$.user.id").value(1));
        }

        @Test
        @DisplayName("FAILURE: Wrong password → 401 Unauthorized")
        void login_wrongPassword_shouldReturn401() throws Exception {
            when(authService.login(any())).thenThrow(
                new InvalidCredentialsException("Invalid email or password")
            );

            mockMvc.perform(post("/api/v1/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                    .value("Invalid email or password"));
        }

        @Test
        @DisplayName("FAILURE: Blank email → 400 Bad Request")
        void login_blankEmail_shouldReturn400() throws Exception {
            LoginRequest req = validRequest();
            req.setEmail("");

            mockMvc.perform(post("/api/v1/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
        }

        @Test
        @DisplayName("FAILURE: Blank password → 400 Bad Request")
        void login_blankPassword_shouldReturn400() throws Exception {
            LoginRequest req = validRequest();
            req.setPassword("");

            mockMvc.perform(post("/api/v1/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // GET /api/v1/auth/profile
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("GET /profile")
    class GetProfileEndpointTests {

        @Test
        @WithMockUser
        @DisplayName("SUCCESS: Authenticated user → 200 OK with profile")
        void getProfile_authenticatedUser_shouldReturn200() throws Exception {
            when(authService.getUserById(1L)).thenReturn(mockUserResponse);

            mockMvc.perform(get("/api/v1/auth/profile")
                    .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("driver@test.com"))
                .andExpect(jsonPath("$.fullName").value("John Driver"))
                .andExpect(jsonPath("$.role").value("DRIVER"));
        }

        @Test
        @WithMockUser
        @DisplayName("FAILURE: Non-existent user → 404 Not Found")
        void getProfile_nonExistentUser_shouldReturn404() throws Exception {
            when(authService.getUserById(999L)).thenThrow(
                new ResourceNotFoundException("User not found with id: 999")
            );

            mockMvc.perform(get("/api/v1/auth/profile")
                    .header("X-User-Id", "999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                    .value("User not found with id: 999"));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // PUT /api/v1/auth/profile
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("PUT /profile")
    class UpdateProfileEndpointTests {

        @Test
        @WithMockUser
        @DisplayName("SUCCESS: Valid update request → 200 OK")
        void updateProfile_validRequest_shouldReturn200() throws Exception {
            UpdateProfileRequest req = new UpdateProfileRequest();
            req.setFullName("John Updated");
            req.setPhone("9999999999");

            when(authService.updateProfile(eq(1L), any()))
                .thenReturn(mockUserResponse);

            mockMvc.perform(put("/api/v1/auth/profile")
                    .with(csrf())
                    .header("X-User-Id", "1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("driver@test.com"));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // PUT /api/v1/auth/password
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("PUT /password")
    class ChangePasswordEndpointTests {

        @Test
        @WithMockUser
        @DisplayName("SUCCESS: Valid password change → 200 OK")
        void changePassword_validRequest_shouldReturn200() throws Exception {
            ChangePasswordRequest req = new ChangePasswordRequest();
            req.setCurrentPassword("Password@123");
            req.setNewPassword("NewPassword@456");

            doNothing().when(authService).changePassword(eq(1L), any());

            mockMvc.perform(put("/api/v1/auth/password")
                    .with(csrf())
                    .header("X-User-Id", "1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                    .value("Password changed successfully"));
        }

        @Test
        @WithMockUser
        @DisplayName("FAILURE: Wrong current password → 401 Unauthorized")
        void changePassword_wrongCurrent_shouldReturn401() throws Exception {
            ChangePasswordRequest req = new ChangePasswordRequest();
            req.setCurrentPassword("WrongPass");
            req.setNewPassword("NewPassword@456");

            doThrow(new InvalidCredentialsException("Current password is incorrect"))
                .when(authService).changePassword(anyLong(), any());

            mockMvc.perform(put("/api/v1/auth/password")
                    .with(csrf())
                    .header("X-User-Id", "1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                    .value("Current password is incorrect"));
        }

        @Test
        @WithMockUser
        @DisplayName("FAILURE: Blank new password → 400 Bad Request")
        void changePassword_blankNewPassword_shouldReturn400() throws Exception {
            ChangePasswordRequest req = new ChangePasswordRequest();
            req.setCurrentPassword("Password@123");
            req.setNewPassword("");

            mockMvc.perform(put("/api/v1/auth/password")
                    .with(csrf())
                    .header("X-User-Id", "1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword").exists());
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // DELETE /api/v1/auth/deactivate
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("DELETE /deactivate")
    class DeactivateEndpointTests {

        @Test
        @WithMockUser
        @DisplayName("SUCCESS: Valid deactivation → 200 OK")
        void deactivate_existingUser_shouldReturn200() throws Exception {
            doNothing().when(authService).deactivateAccount(1L);

            mockMvc.perform(delete("/api/v1/auth/deactivate")
                    .with(csrf())
                    .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                    .value("Account deactivated successfully"));
        }

        @Test
        @WithMockUser
        @DisplayName("FAILURE: Non-existent user → 404 Not Found")
        void deactivate_nonExistentUser_shouldReturn404() throws Exception {
            doThrow(new ResourceNotFoundException("User not found: 999"))
                .when(authService).deactivateAccount(999L);

            mockMvc.perform(delete("/api/v1/auth/deactivate")
                    .with(csrf())
                    .header("X-User-Id", "999"))
                .andExpect(status().isNotFound());
        }
    }
}