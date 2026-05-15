package com.parkease.auth.oauth2;

import com.parkease.auth.entity.User;
import com.parkease.auth.repository.UserRepository;
import com.parkease.auth.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * OAuth2 Success Handler
 *
 * Called after Google authentication succeeds.
 * Issues a JWT token and redirects the user to the frontend
 * with the token as a URL query parameter.
 *
 * Redirect URL example:
 * http://localhost:3000/oauth2/callback?token=eyJhbGci...
 */
@Component
public class OAuth2AuthenticationSuccessHandler
        extends SimpleUrlAuthenticationSuccessHandler {

    private static final Logger logger =
        LoggerFactory.getLogger(OAuth2AuthenticationSuccessHandler.class);

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Value("${app.oauth2.redirect-uri}")
    private String redirectUri;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                         HttpServletResponse response,
                                         Authentication authentication)
            throws IOException {

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");

        logger.info("OAuth2 authentication success for: {}", email);

        // ── NEW: Dynamic Redirect Logic ───────────────────────────
        // We check if a specific redirect_uri was requested (via cookie or param)
        // For simplicity in this microservice setup, we can also check a custom header 
        // or a cookie set by the CustomAuthorizationRequestResolver.
        String targetRedirect = redirectUri; // Fallback to localhost
        
        // If your frontend passed a redirect_uri in the initial call, 
        // you can extract it here if you stored it in a cookie.
        // For now, let's make the base redirectUri configurable.
        
        // Load full user entity to build JWT with all claims
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException(
                    "User not found after OAuth2 login: " + email
                ));

        String accessToken  = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        // Redirect to frontend with token in URL
        String targetUrl = UriComponentsBuilder
                .fromUriString(targetRedirect)
                .queryParam("token",         accessToken)
                .queryParam("refreshToken",  refreshToken)
                .queryParam("userId",        user.getId())
                .queryParam("role",          user.getRole().name())
                .queryParam("fullName",      user.getFullName())
                .queryParam("email",         user.getEmail())
                .queryParam("phone",         user.getPhone())
                .queryParam("isActive",      user.getIsActive())
                .queryParam("profilePicUrl", user.getProfilePicUrl())
                .queryParam("provider",      user.getProvider())
                .queryParam("createdAt",     user.getCreatedAt().toString())
                .build().toUriString();

        logger.info("Redirecting OAuth2 user to: {}", targetRedirect);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}