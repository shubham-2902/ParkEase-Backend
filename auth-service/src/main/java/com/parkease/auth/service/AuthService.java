package com.parkease.auth.service;

import com.parkease.auth.dto.request.*;
import com.parkease.auth.dto.response.*;
import java.util.List;

public interface AuthService {
    AuthResponse  register(RegisterRequest request);
    AuthResponse  login(LoginRequest request);
    AuthResponse  refreshToken(String refreshToken);
    UserResponse  getUserById(Long id);
    UserResponse  getUserByEmail(String email);
    UserResponse  updateProfile(Long userId, UpdateProfileRequest request);
    void          changePassword(Long userId, ChangePasswordRequest request);
    void          deactivateAccount(Long userId);
    boolean       validateToken(String token);

    // Administrative methods
    List<UserResponse> getAllUsers();
    void suspendUser(Long userId);
    void          activateUser(Long userId);
    void          deleteUser(Long userId);

    // Password Reset Flow
    void          forgotPassword(ForgotPasswordRequest request);
    void          resetPassword(ResetPasswordRequest request);
}