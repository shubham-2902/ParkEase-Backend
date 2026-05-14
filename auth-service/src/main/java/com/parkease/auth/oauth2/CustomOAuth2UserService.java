package com.parkease.auth.oauth2;

import com.parkease.auth.entity.User;
import com.parkease.auth.enums.Role;
import com.parkease.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpSession;

import java.util.Optional;

/**
 * Custom OAuth2 User Service
 *
 * Called by Spring Security after Google authentication succeeds.
 * Either finds existing user or auto-registers them as DRIVER.
 *
 * Flow:
 * 1. User clicks "Login with Google"
 * 2. Google authenticates → calls back with user info
 * 3. THIS SERVICE runs: create/update user in DB
 * 4. OAuth2AuthenticationSuccessHandler runs: issue JWT
 */
@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private static final Logger logger =
        LoggerFactory.getLogger(CustomOAuth2UserService.class);

    @Autowired
    private UserRepository userRepository;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest)
            throws OAuth2AuthenticationException {

        // Load user attributes from Google
        OAuth2User oAuth2User = super.loadUser(userRequest);

        String registrationId = userRequest.getClientRegistration()
                .getRegistrationId(); // "google"

        logger.info("OAuth2 login via provider: {}", registrationId);

        // Currently only Google is supported
        // Add GitHub, Facebook etc. here with if/else
        OAuth2UserInfo userInfo = new GoogleOAuth2UserInfo(
            oAuth2User.getAttributes()
        );

        // Auto-register or update existing user
        processOAuth2User(registrationId, userInfo);

        return oAuth2User;
    }

    void processOAuth2User(String provider, OAuth2UserInfo userInfo) {

        if (userInfo.getEmail() == null || userInfo.getEmail().isEmpty()) {
            throw new OAuth2AuthenticationException(
                "Email not provided by OAuth2 provider"
            );
        }

        Optional<User> existingUser = userRepository
                .findByProviderAndProviderId(provider, userInfo.getId());

        if (existingUser.isPresent()) {
            if (!existingUser.get().getIsActive()) {
                logger.warn("Suspended user attempted OAuth2 login: {}", userInfo.getEmail());
                throw new OAuth2AuthenticationException("Your account is suspended. Please contact support.");
            }
            // Update existing OAuth2 user's profile info
            logger.info("Updating existing OAuth2 user: {}", userInfo.getEmail());
            updateExistingUser(existingUser.get(), userInfo);
        } else {
            // Check if user registered with email before
            Optional<User> emailUser = userRepository
                    .findByEmail(userInfo.getEmail());

            if (emailUser.isPresent()) {
                if (!emailUser.get().getIsActive()) {
                    logger.warn("Suspended user attempted to link Google: {}", userInfo.getEmail());
                    throw new OAuth2AuthenticationException("Your account is suspended. Linking is not allowed.");
                }
                // Link Google account to existing email account
                logger.info("Linking Google to existing email account: {}",
                    userInfo.getEmail());
                linkOAuth2ToExistingUser(emailUser.get(), provider, userInfo);
            } else {
                // Brand new user — register them automatically as DRIVER
                logger.info("Registering new OAuth2 user: {}", userInfo.getEmail());
                registerNewOAuth2User(provider, userInfo);
            }
        }
    }

    private void updateExistingUser(User user, OAuth2UserInfo userInfo) {
        user.setFullName(userInfo.getName());
        user.setProfilePicUrl(userInfo.getImageUrl());
        userRepository.save(user);
    }

    private void linkOAuth2ToExistingUser(User user,
                                           String provider,
                                           OAuth2UserInfo userInfo) {
        user.setProvider(provider);
        user.setProviderId(userInfo.getId());
        user.setProfilePicUrl(userInfo.getImageUrl());
        userRepository.save(user);
    }

    private void registerNewOAuth2User(String provider, OAuth2UserInfo userInfo) {
        // Retrieve the role we saved in the session during initiation
        Role finalRole = Role.DRIVER; // Default
        
        ServletRequestAttributes attr = (ServletRequestAttributes) 
            RequestContextHolder.currentRequestAttributes();
        HttpSession session = attr.getRequest().getSession(false);
        
        if (session != null) {
            String savedRole = (String) session.getAttribute("OAUTH2_TEMP_ROLE");
            if (savedRole != null) {
                try {
                    finalRole = Role.valueOf(savedRole);
                    logger.info("Assigning role from session: {}", finalRole);
                } catch (Exception e) {
                    logger.warn("Invalid role in session: {}, defaulting to DRIVER", savedRole);
                }
                // Clean up session
                session.removeAttribute("OAUTH2_TEMP_ROLE");
            }
        }

        User newUser = User.builder()
                .fullName(userInfo.getName())
                .email(userInfo.getEmail())
                .profilePicUrl(userInfo.getImageUrl())
                .role(finalRole)
                .provider(provider)
                .providerId(userInfo.getId())
                .isActive(true)
                .build();
        userRepository.save(newUser);
    }
}