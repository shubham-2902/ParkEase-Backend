package com.parkease.auth.oauth2;

import com.parkease.auth.entity.User;
import com.parkease.auth.enums.Role;
import com.parkease.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomOAuth2UserService Tests")
class CustomOAuth2UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomOAuth2UserService oAuth2UserService;

    private Map<String, Object> googleAttributes;
    private User existingGoogleUser;
    private User existingEmailUser;

    @BeforeEach
    void setUp() {
        // Mocking RequestContext to avoid NPE in registerNewOAuth2User
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        googleAttributes = Map.of(
            "sub",     "google-uid-12345",
            "name",    "John Google",
            "email",   "john@gmail.com",
            "picture", "https://photo.google.com/pic.jpg"
        );

        existingGoogleUser = User.builder()
                .id(1L)
                .fullName("Old Name")
                .email("john@gmail.com")
                .role(Role.DRIVER)
                .provider("google")
                .providerId("google-uid-12345")
                .isActive(true)
                .build();

        existingEmailUser = User.builder()
                .id(2L)
                .fullName("John Local")
                .email("john@gmail.com")
                .passwordHash("$2a$12$encoded")
                .role(Role.DRIVER)
                .provider("local")
                .isActive(true)
                .build();
    }

    @Nested
    @DisplayName("Scenario 1: Returning Google User")
    class ReturningGoogleUserTests {
        @Test
        @DisplayName("Should update name and photo for returning Google user")
        void processOAuth2_returningGoogleUser_shouldUpdateProfile() {
            lenient().when(userRepository.findByProviderAndProviderId("google", "google-uid-12345"))
                    .thenReturn(Optional.of(existingGoogleUser));
            lenient().when(userRepository.save(any())).thenReturn(existingGoogleUser);

            oAuth2UserService.processOAuth2User("google", new GoogleOAuth2UserInfo(googleAttributes));

            verify(userRepository).save(argThat(user ->
                "John Google".equals(user.getFullName()) &&
                "https://photo.google.com/pic.jpg".equals(user.getProfilePicUrl())
            ));
        }
    }

    @Nested
    @DisplayName("Scenario 2: Link Google to Existing Email Account")
    class LinkAccountTests {
        @Test
        @DisplayName("Should link Google account to existing local user")
        void processOAuth2_existingEmailUser_shouldLinkGoogleAccount() {
            lenient().when(userRepository.findByProviderAndProviderId(anyString(), anyString()))
                .thenReturn(Optional.empty());
            lenient().when(userRepository.findByEmail("john@gmail.com"))
                .thenReturn(Optional.of(existingEmailUser));
            lenient().when(userRepository.save(any())).thenReturn(existingEmailUser);

            oAuth2UserService.processOAuth2User("google", new GoogleOAuth2UserInfo(googleAttributes));

            verify(userRepository).save(argThat(user ->
                "google".equals(user.getProvider()) &&
                "google-uid-12345".equals(user.getProviderId())
            ));
        }
    }

    @Nested
    @DisplayName("Scenario 3: Register New Google User")
    class NewGoogleUserTests {
        @Test
        @DisplayName("Should register new user with DRIVER role and google provider")
        void processOAuth2_newGoogleUser_shouldRegisterAsDriver() {
            lenient().when(userRepository.findByProviderAndProviderId(anyString(), anyString()))
                .thenReturn(Optional.empty());
            lenient().when(userRepository.findByEmail("john@gmail.com"))
                .thenReturn(Optional.empty());

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

            oAuth2UserService.processOAuth2User("google", new GoogleOAuth2UserInfo(googleAttributes));

            verify(userRepository).save(captor.capture());
            User saved = captor.getValue();

            assertThat(saved.getRole()).isEqualTo(Role.DRIVER);
            assertThat(saved.getProvider()).isEqualTo("google");
            assertThat(saved.getIsActive()).isTrue();
        }
    }
}