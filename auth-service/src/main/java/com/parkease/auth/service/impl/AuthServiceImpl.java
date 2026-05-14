package com.parkease.auth.service.impl;

import com.parkease.auth.dto.request.*;
import com.parkease.auth.dto.response.*;
import com.parkease.auth.entity.PasswordResetToken;
import com.parkease.auth.entity.User;
import com.parkease.auth.enums.Role;
import com.parkease.auth.exception.*;
import com.parkease.auth.repository.PasswordResetTokenRepository;
import com.parkease.auth.repository.UserRepository;
import com.parkease.auth.service.AuthService;
import com.parkease.auth.util.JwtUtil;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final Logger logger =
        LoggerFactory.getLogger(AuthServiceImpl.class);

    @Autowired private UserRepository               userRepository;
    @Autowired private PasswordResetTokenRepository tokenRepository;
    @Autowired private JwtUtil                      jwtUtil;
    @Autowired private PasswordEncoder              passwordEncoder;
    @Autowired private AuthenticationManager         authenticationManager;
    @Autowired private JavaMailSender               mailSender;

    @Value("${app.jwt.expiration}")
    private Long jwtExpiration;

    // ── REGISTER ─────────────────────────────────────────────────
    @Override
    public AuthResponse register(RegisterRequest request) {
        logger.info("Registering new user: {}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException(
                "Email already registered: " + request.getEmail()
            );
        }

        // Prevent ADMIN creation via public API
        if (Role.ADMIN.equals(request.getRole())) {
            throw new IllegalArgumentException("ADMIN registration is not allowed via public API.");
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .role(request.getRole())
                .provider("local")
                .isActive(true)
                .build();

        User saved = userRepository.save(user);
        logger.info("User registered successfully with id: {}", saved.getId());

        return buildAuthResponse(saved);
    }

    // ── LOGIN ────────────────────────────────────────────────────
    @Override
    public AuthResponse login(LoginRequest request) {
        logger.info("Login attempt for: {}", request.getEmail());

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    request.getEmail(),
                    request.getPassword()
                )
            );
        } catch (BadCredentialsException e) {
            logger.warn("Invalid credentials for: {}", request.getEmail());
            throw new InvalidCredentialsException("Invalid email or password");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException(
                    "User not found: " + request.getEmail()
                ));

        if (!user.getIsActive()) {
            throw new InvalidCredentialsException("Account is deactivated");
        }

        logger.info("Login successful for userId: {}", user.getId());
        return buildAuthResponse(user);
    }

    // ── REFRESH TOKEN ─────────────────────────────────────────────
    @Override
    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new InvalidCredentialsException("Invalid or expired refresh token");
        }

        String email = jwtUtil.extractEmail(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException(
                    "User not found for token"
                ));

        if (!user.getIsActive()) {
            throw new InvalidCredentialsException("Account is suspended. Token refresh denied.");
        }

        return buildAuthResponse(user);
    }

    // ── GET USER BY ID ───────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "User not found with id: " + id
                ));
        return mapToUserResponse(user);
    }

    // ── GET USER BY EMAIL ────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "User not found with email: " + email
                ));
        return mapToUserResponse(user);
    }

    // ── UPDATE PROFILE ───────────────────────────────────────────
    @Override
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        logger.info("Updating profile for userId: {}", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "User not found: " + userId
                ));

        if (request.getFullName()     != null) user.setFullName(request.getFullName());
        if (request.getPhone()        != null) user.setPhone(request.getPhone());
        if (request.getProfilePicUrl()!= null) user.setProfilePicUrl(request.getProfilePicUrl());


        return mapToUserResponse(userRepository.save(user));
    }

    // ── CHANGE PASSWORD ──────────────────────────────────────────
    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        logger.info("Password change request for userId: {}", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "User not found: " + userId
                ));

        if (!passwordEncoder.matches(request.getCurrentPassword(),
                user.getPasswordHash())) {
            throw new InvalidCredentialsException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        logger.info("Password changed successfully for userId: {}", userId);
    }

    // ── DEACTIVATE ACCOUNT ───────────────────────────────────────
    @Override
    public void deactivateAccount(Long userId) {
        logger.info("Deactivating account for userId: {}", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "User not found: " + userId
                ));

        user.setIsActive(false);
        userRepository.save(user);
        logger.info("Account deactivated for userId: {}", userId);
    }

    @Override
    public boolean validateToken(String token) {
        return jwtUtil.validateToken(token);
    }

    // ── ADMINISTRATIVE METHODS ────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        logger.info("Admin: Fetching all users");
        return userRepository.findAll().stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void suspendUser(Long userId) {
        logger.info("Admin: Suspending userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (Role.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException("Cannot suspend an ADMIN user.");
        }
        user.setIsActive(false);
        userRepository.save(user);
    }

    @Override
    public void activateUser(Long userId) {
        logger.info("Admin: Activating userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setIsActive(true);
        userRepository.save(user);
    }

    @Override
    public void deleteUser(Long userId) {
        logger.info("Admin: Deleting userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        
        if (Role.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException("Cannot delete an ADMIN user.");
        }
        
        userRepository.delete(user);
    }

    // ── PASSWORD RESET ───────────────────────────────────────────

    @Override
    public void forgotPassword(ForgotPasswordRequest request) {
        logger.info("Password reset requested for: {}", request.getEmail());
        
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.getEmail()));

        if (!user.getIsActive()) {
            throw new InvalidCredentialsException("Account is suspended. Password reset is disabled.");
        }

        // 1. Delete existing tokens if any
        tokenRepository.deleteByUser(user);

        // 2. Generate and save new 6-digit OTP
        String otp = String.valueOf(new Random().nextInt(900000) + 100000);
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(otp)
                .user(user)
                .expiryDate(LocalDateTime.now().plusMinutes(10)) // 10 mins validity
                .build();
        tokenRepository.save(resetToken);

        // 3. Send Email
        sendOtpEmail(user.getEmail(), otp);
    }

    @Override
    public void resetPassword(ResetPasswordRequest request) {
        logger.info("Resetting password using token");

        PasswordResetToken resetToken = tokenRepository.findByToken(request.getToken())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid or expired reset token"));

        if (resetToken.isExpired()) {
            tokenRepository.delete(resetToken);
            throw new InvalidCredentialsException("Reset token has expired");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Cleanup token
        tokenRepository.delete(resetToken);
        logger.info("Password reset successfully for user: {}", user.getEmail());
    }

    private void sendOtpEmail(String toEmail, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            
            helper.setFrom("noreply@parkease.com");
            helper.setTo(toEmail);
            helper.setSubject("🔢 Your ParkEase Password Reset OTP");
            
            String content = """
                <div style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px; border: 1px solid #eee; border-radius: 10px;">
                    <h2 style="color: #1a73e8; text-align: center;">ParkEase Password Reset</h2>
                    <p>Hello,</p>
                    <p>Use the One-Time Password (OTP) below to reset your password. This OTP is valid for <b>10 minutes</b>.</p>
                    <div style="background: #f8f9fa; padding: 20px; text-align: center; border-radius: 8px; margin: 20px 0;">
                        <span style="font-size: 32px; font-weight: bold; letter-spacing: 10px; color: #1a73e8;">%s</span>
                    </div>
                    <p>If you did not request this, please ignore this email.</p>
                    <hr style="border: none; border-top: 1px solid #eee; margin: 20px 0;">
                    <p style="color: #666; font-size: 12px; text-align: center;">— ParkEase Team</p>
                </div>
                """.formatted(otp);
            
            helper.setText(content, true);
            mailSender.send(message);
            logger.info("Reset password OTP sent to: {}", toEmail);
            
        } catch (MessagingException e) {
            logger.error("Failed to send reset email: {}", e.getMessage());
            throw new RuntimeException("Email delivery failed");
        }
    }

    // ── PRIVATE HELPERS ──────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user) {
        return AuthResponse.builder()
                .accessToken(jwtUtil.generateAccessToken(user))
                .refreshToken(jwtUtil.generateRefreshToken(user))
                .tokenType("Bearer")
                .expiresIn(jwtExpiration)
                .user(mapToUserResponse(user))
                .build();
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())

                .profilePicUrl(user.getProfilePicUrl())
                .isActive(user.getIsActive())
                .provider(user.getProvider())
                .createdAt(user.getCreatedAt())
                .build();
    }
}