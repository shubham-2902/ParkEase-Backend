package com.parkease.auth.service;

import com.parkease.auth.dto.request.*;
import com.parkease.auth.dto.response.*;
import com.parkease.auth.entity.User;
import com.parkease.auth.enums.Role;
import com.parkease.auth.exception.*;
import com.parkease.auth.repository.UserRepository;
import com.parkease.auth.service.impl.AuthServiceImpl;
import com.parkease.auth.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Service layer tests — business logic only.
 * Uses Mockito to mock all dependencies.
 * No Spring context loaded.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthServiceImpl Tests")
class AuthServiceImplTest {

    @Mock private UserRepository        userRepository;
    @Mock private JwtUtil               jwtUtil;
    @Mock private PasswordEncoder       passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthServiceImpl authService;

    private User activeDriver;
    private User inactiveDriver;
    private User googleDriver;
    private RegisterRequest registerRequest;
    private LoginRequest    loginRequest;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "jwtExpiration", 86400000L);

        activeDriver = User.builder()
                .id(1L).fullName("John Driver")
                .email("driver@test.com")
                .passwordHash("$2a$12$encodedPassword")
                .role(Role.DRIVER)
                .provider("local")
                .isActive(true)
                .build();

        inactiveDriver = User.builder()
                .id(2L).fullName("Inactive User")
                .email("inactive@test.com")
                .passwordHash("$2a$12$encodedPassword")
                .role(Role.DRIVER)
                .provider("local")
                .isActive(false)
                .build();

        googleDriver = User.builder()
                .id(3L).fullName("Google User")
                .email("google@gmail.com")
                .role(Role.DRIVER)
                .provider("google")
                .providerId("google-uid-123")
                .isActive(true)
                .build();

        registerRequest = new RegisterRequest();
        registerRequest.setFullName("John Driver");
        registerRequest.setEmail("driver@test.com");
        registerRequest.setPassword("Password@123");
        registerRequest.setPhone("9876543210");
        registerRequest.setRole(Role.DRIVER);

        loginRequest = new LoginRequest();
        loginRequest.setEmail("driver@test.com");
        loginRequest.setPassword("Password@123");
    }

    // ═══════════════════════════════════════════════════════════════
    // register() Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("register()")
    class RegisterTests {

        @Test
        @DisplayName("SUCCESS: Should register new user and return AuthResponse")
        void register_newUser_shouldReturnAuthResponse() {
            when(userRepository.existsByEmail("driver@test.com")).thenReturn(false);
            when(passwordEncoder.encode("Password@123")).thenReturn("$2a$12$encoded");
            when(userRepository.save(any(User.class))).thenReturn(activeDriver);
            when(jwtUtil.generateAccessToken(any())).thenReturn("access-token");
            when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh-token");

            AuthResponse response = authService.register(registerRequest);

            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("access-token");
            assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
            assertThat(response.getTokenType()).isEqualTo("Bearer");
            assertThat(response.getUser().getEmail()).isEqualTo("driver@test.com");
        }

        @Test
        @DisplayName("SUCCESS: Should encode password before saving")
        void register_shouldEncodePassword() {
            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode("Password@123")).thenReturn("$2a$12$encoded");
            when(userRepository.save(any())).thenReturn(activeDriver);
            when(jwtUtil.generateAccessToken(any())).thenReturn("token");
            when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh");

            authService.register(registerRequest);

            // Ensure password was encoded — never store raw password
            verify(passwordEncoder).encode("Password@123");
        }

        @Test
        @DisplayName("SUCCESS: Should assign correct role from request")
        void register_withManagerRole_shouldSaveAsManager() {
            registerRequest.setRole(Role.MANAGER);
            registerRequest.setEmail("manager@test.com");

            User savedManager = User.builder()
                    .id(10L).email("manager@test.com")
                    .role(Role.MANAGER).isActive(true).build();

            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("encoded");
            when(userRepository.save(any())).thenReturn(savedManager);
            when(jwtUtil.generateAccessToken(any())).thenReturn("token");
            when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh");

            AuthResponse response = authService.register(registerRequest);

            assertThat(response.getUser().getRole()).isEqualTo(Role.MANAGER);
        }

        @Test
        @DisplayName("FAILURE: Should throw when email already exists")
        void register_duplicateEmail_shouldThrowUserAlreadyExistsException() {
            when(userRepository.existsByEmail("driver@test.com")).thenReturn(true);

            assertThrows(UserAlreadyExistsException.class,
                () -> authService.register(registerRequest));

            // Should never reach save()
            verify(userRepository, never()).save(any());
            verify(passwordEncoder, never()).encode(any());
        }

        @Test
        @DisplayName("FAILURE: Should throw when trying to register as ADMIN")
        void register_asAdmin_shouldThrowIllegalArgumentException() {
            registerRequest.setRole(Role.ADMIN);
            assertThrows(IllegalArgumentException.class, () -> authService.register(registerRequest));
        }

        @Test
        @DisplayName("EDGE: Should set provider as 'local' by default")
        void register_shouldSetProviderAsLocal() {
            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("encoded");
            when(userRepository.save(any())).thenReturn(activeDriver);
            when(jwtUtil.generateAccessToken(any())).thenReturn("token");
            when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh");

            authService.register(registerRequest);

            verify(userRepository).save(argThat(user ->
                "local".equals(user.getProvider())
            ));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // login() Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("login()")
    class LoginTests {

        @Test
        @DisplayName("SUCCESS: Valid credentials should return AuthResponse")
        void login_validCredentials_shouldReturnAuthResponse() {
            when(userRepository.findByEmail("driver@test.com"))
                .thenReturn(Optional.of(activeDriver));
            when(jwtUtil.generateAccessToken(activeDriver)).thenReturn("access");
            when(jwtUtil.generateRefreshToken(activeDriver)).thenReturn("refresh");

            AuthResponse response = authService.login(loginRequest);

            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("access");
            assertThat(response.getUser().getRole()).isEqualTo(Role.DRIVER);
        }

        @Test
        @DisplayName("SUCCESS: AuthenticationManager should be called with credentials")
        void login_shouldCallAuthenticationManager() {
            when(userRepository.findByEmail(anyString()))
                .thenReturn(Optional.of(activeDriver));
            when(jwtUtil.generateAccessToken(any())).thenReturn("token");
            when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh");

            authService.login(loginRequest);

            verify(authenticationManager).authenticate(
                any(UsernamePasswordAuthenticationToken.class)
            );
        }

        @Test
        @DisplayName("FAILURE: Wrong password should throw InvalidCredentialsException")
        void login_wrongPassword_shouldThrowInvalidCredentialsException() {
            doThrow(new BadCredentialsException("Bad credentials"))
                .when(authenticationManager).authenticate(any());

            assertThrows(InvalidCredentialsException.class,
                () -> authService.login(loginRequest));
        }

        @Test
        @DisplayName("FAILURE: Non-existent user should throw InvalidCredentialsException")
        void login_nonExistentUser_shouldThrowException() {
            when(userRepository.findByEmail(anyString()))
                .thenReturn(Optional.empty());

            assertThrows(InvalidCredentialsException.class,
                () -> authService.login(loginRequest));
        }

        @Test
        @DisplayName("FAILURE: Deactivated account should throw InvalidCredentialsException")
        void login_deactivatedAccount_shouldThrowInvalidCredentialsException() {
            when(userRepository.findByEmail("inactive@test.com"))
                .thenReturn(Optional.of(inactiveDriver));

            loginRequest.setEmail("inactive@test.com");

            assertThrows(InvalidCredentialsException.class,
                () -> authService.login(loginRequest));
        }

        @Test
        @DisplayName("EDGE: Login should not expose password in response")
        void login_response_shouldNotContainPassword() {
            when(userRepository.findByEmail(anyString()))
                .thenReturn(Optional.of(activeDriver));
            when(jwtUtil.generateAccessToken(any())).thenReturn("token");
            when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh");

            AuthResponse response = authService.login(loginRequest);

            // UserResponse must not have a password field
            assertThat(response.getUser()).isNotNull();
            // Verify via reflection that password is not in UserResponse
            assertThat(response.getUser().getClass().getDeclaredFields())
                .extracting(java.lang.reflect.Field::getName)
                .doesNotContain("password", "passwordHash");
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // refreshToken() Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("refreshToken()")
    class RefreshTokenTests {

        @Test
        @DisplayName("SUCCESS: Valid refresh token should return new AuthResponse")
        void refreshToken_validToken_shouldReturnNewAuthResponse() {
            when(jwtUtil.validateToken("valid-refresh")).thenReturn(true);
            when(jwtUtil.extractEmail("valid-refresh"))
                .thenReturn("driver@test.com");
            when(userRepository.findByEmail("driver@test.com"))
                .thenReturn(Optional.of(activeDriver));
            when(jwtUtil.generateAccessToken(any())).thenReturn("new-access");
            when(jwtUtil.generateRefreshToken(any())).thenReturn("new-refresh");

            AuthResponse response = authService.refreshToken("valid-refresh");

            assertThat(response.getAccessToken()).isEqualTo("new-access");
        }

        @Test
        @DisplayName("FAILURE: Invalid refresh token should throw exception")
        void refreshToken_invalidToken_shouldThrowException() {
            when(jwtUtil.validateToken("bad-refresh")).thenReturn(false);

            assertThrows(InvalidCredentialsException.class,
                () -> authService.refreshToken("bad-refresh"));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // getUserById() Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getUserById()")
    class GetUserByIdTests {

        @Test
        @DisplayName("SUCCESS: Should return UserResponse for existing user")
        void getUserById_existingUser_shouldReturnUserResponse() {
            when(userRepository.findById(1L))
                .thenReturn(Optional.of(activeDriver));

            UserResponse response = authService.getUserById(1L);

            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getEmail()).isEqualTo("driver@test.com");
            assertThat(response.getRole()).isEqualTo(Role.DRIVER);
        }

        @Test
        @DisplayName("FAILURE: Non-existent ID should throw ResourceNotFoundException")
        void getUserById_nonExistentId_shouldThrowResourceNotFoundException() {
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                () -> authService.getUserById(999L));
        }

        @Test
        @DisplayName("EDGE: Negative ID should throw ResourceNotFoundException")
        void getUserById_negativeId_shouldThrowException() {
            when(userRepository.findById(-1L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                () -> authService.getUserById(-1L));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // updateProfile() Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("updateProfile()")
    class UpdateProfileTests {

        @Test
        @DisplayName("SUCCESS: Should update all provided fields")
        void updateProfile_allFields_shouldUpdateUser() {
            UpdateProfileRequest req = new UpdateProfileRequest();
            req.setFullName("Updated Name");
            req.setPhone("9999999999");
            req.setProfilePicUrl("https://new-pic.url");


            when(userRepository.findById(1L))
                .thenReturn(Optional.of(activeDriver));
            when(userRepository.save(any())).thenReturn(activeDriver);

            authService.updateProfile(1L, req);

            verify(userRepository).save(argThat(user ->
                "Updated Name".equals(user.getFullName()) &&
                "9999999999".equals(user.getPhone())

            ));
        }

        @Test
        @DisplayName("SUCCESS: Null fields should not overwrite existing values")
        void updateProfile_nullFields_shouldNotOverwriteExistingValues() {
            UpdateProfileRequest req = new UpdateProfileRequest();
            req.setFullName("New Name");
            // phone, profilePicUrl, vehiclePlate = null → should NOT overwrite

            activeDriver.setPhone("9876543210");

            when(userRepository.findById(1L))
                .thenReturn(Optional.of(activeDriver));
            when(userRepository.save(any())).thenReturn(activeDriver);

            authService.updateProfile(1L, req);

            verify(userRepository).save(argThat(user ->
                // Phone should remain unchanged
                "9876543210".equals(user.getPhone())
            ));
        }

        @Test
        @DisplayName("FAILURE: Non-existent user should throw ResourceNotFoundException")
        void updateProfile_nonExistentUser_shouldThrowException() {
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                () -> authService.updateProfile(999L, new UpdateProfileRequest()));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // changePassword() Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("changePassword()")
    class ChangePasswordTests {

        private ChangePasswordRequest buildRequest(String current, String newPass) {
            ChangePasswordRequest req = new ChangePasswordRequest();
            req.setCurrentPassword(current);
            req.setNewPassword(newPass);
            return req;
        }

        @Test
        @DisplayName("SUCCESS: Correct current password should update password")
        void changePassword_correctCurrent_shouldSucceed() {
            when(userRepository.findById(1L))
                .thenReturn(Optional.of(activeDriver));
            when(passwordEncoder.matches("Password@123",
                activeDriver.getPasswordHash())).thenReturn(true);
            when(passwordEncoder.encode("NewPassword@456"))
                .thenReturn("$new$encoded");

            assertDoesNotThrow(() -> authService.changePassword(1L,
                buildRequest("Password@123", "NewPassword@456")));

            verify(userRepository).save(argThat(user ->
                "$new$encoded".equals(user.getPasswordHash())
            ));
        }

        @Test
        @DisplayName("FAILURE: Wrong current password should throw exception")
        void changePassword_wrongCurrent_shouldThrowInvalidCredentialsException() {
            when(userRepository.findById(1L))
                .thenReturn(Optional.of(activeDriver));
            when(passwordEncoder.matches(anyString(), anyString()))
                .thenReturn(false);

            assertThrows(InvalidCredentialsException.class,
                () -> authService.changePassword(1L,
                    buildRequest("WrongPass", "NewPass@456")));

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("FAILURE: Non-existent user should throw ResourceNotFoundException")
        void changePassword_nonExistentUser_shouldThrowException() {
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                () -> authService.changePassword(999L,
                    buildRequest("any", "any")));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // deactivateAccount() Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("deactivateAccount()")
    class DeactivateAccountTests {

        @Test
        @DisplayName("SUCCESS: Should set isActive = false")
        void deactivateAccount_existingUser_shouldSetInactive() {
            when(userRepository.findById(1L))
                .thenReturn(Optional.of(activeDriver));
            when(userRepository.save(any())).thenReturn(activeDriver);

            authService.deactivateAccount(1L);

            assertThat(activeDriver.getIsActive()).isFalse();
            verify(userRepository).save(activeDriver);
        }

        @Test
        @DisplayName("FAILURE: Non-existent user should throw ResourceNotFoundException")
        void deactivateAccount_nonExistentUser_shouldThrowException() {
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                () -> authService.deactivateAccount(999L));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // validateToken() Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("validateToken()")
    class ValidateTokenTests {

        @Test
        @DisplayName("SUCCESS: Valid token should return true")
        void validateToken_valid_shouldReturnTrue() {
            when(jwtUtil.validateToken("valid.token")).thenReturn(true);
            assertTrue(authService.validateToken("valid.token"));
        }

        @Test
        @DisplayName("FAILURE: Invalid token should return false")
        void validateToken_invalid_shouldReturnFalse() {
            when(jwtUtil.validateToken("bad.token")).thenReturn(false);
            assertFalse(authService.validateToken("bad.token"));
        }

        @Test
        @DisplayName("EDGE: Null token should return false")
        void validateToken_null_shouldReturnFalse() {
            when(jwtUtil.validateToken(null)).thenReturn(false);
            assertFalse(authService.validateToken(null));
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // Administrative Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("Administrative Methods")
    class AdministrativeTests {

        @Test
        @DisplayName("SUCCESS: Activate User")
        void activateUser_Success() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(inactiveDriver));
            when(userRepository.save(any())).thenReturn(inactiveDriver);
            authService.activateUser(1L);
            assertTrue(inactiveDriver.getIsActive());
        }

        @Test
        @DisplayName("SUCCESS: Suspend User")
        void suspendUser_Success() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(activeDriver));
            when(userRepository.save(any())).thenReturn(activeDriver);
            authService.suspendUser(1L);
            assertFalse(activeDriver.getIsActive());
        }

        @Test
        @DisplayName("SUCCESS: Delete User")
        void deleteUser_Success() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(activeDriver));
            authService.deleteUser(1L);
            verify(userRepository).delete(activeDriver);
        }

        @Test
        @DisplayName("FAILURE: Cannot Delete ADMIN")
        void deleteUser_Admin_ThrowsException() {
            activeDriver.setRole(Role.ADMIN);
            when(userRepository.findById(1L)).thenReturn(Optional.of(activeDriver));
            assertThrows(IllegalArgumentException.class, () -> authService.deleteUser(1L));
        }
    }
}