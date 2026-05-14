package com.parkease.auth.oauth2;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit tests for OAuth2UserInfo implementations.
 * No Spring context needed — tests the mapping logic only.
 */
@DisplayName("OAuth2 UserInfo Tests")
class OAuth2UserInfoTest {

    // ═══════════════════════════════════════════════════════════════
    // GoogleOAuth2UserInfo Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("GoogleOAuth2UserInfo")
    class GoogleOAuth2UserInfoTests {

        private Map<String, Object> buildGoogleAttributes(String sub,
                                                           String name,
                                                           String email,
                                                           String picture) {
            return Map.of(
                "sub",     sub,
                "name",    name,
                "email",   email,
                "picture", picture
            );
        }

        @Test
        @DisplayName("Should extract Google user ID from 'sub' attribute")
        void getId_shouldReturnSubAttribute() {
            var attrs = buildGoogleAttributes(
                "google-uid-12345", "John Driver",
                "john@gmail.com", "https://photo.url"
            );
            var userInfo = new GoogleOAuth2UserInfo(attrs);

            assertThat(userInfo.getId()).isEqualTo("google-uid-12345");
        }

        @Test
        @DisplayName("Should extract name from 'name' attribute")
        void getName_shouldReturnNameAttribute() {
            var attrs = buildGoogleAttributes(
                "uid-123", "John Driver",
                "john@gmail.com", "https://photo.url"
            );
            var userInfo = new GoogleOAuth2UserInfo(attrs);

            assertThat(userInfo.getName()).isEqualTo("John Driver");
        }

        @Test
        @DisplayName("Should extract email from 'email' attribute")
        void getEmail_shouldReturnEmailAttribute() {
            var attrs = buildGoogleAttributes(
                "uid-123", "John Driver",
                "john@gmail.com", "https://photo.url"
            );
            var userInfo = new GoogleOAuth2UserInfo(attrs);

            assertThat(userInfo.getEmail()).isEqualTo("john@gmail.com");
        }

        @Test
        @DisplayName("Should extract image URL from 'picture' attribute")
        void getImageUrl_shouldReturnPictureAttribute() {
            var attrs = buildGoogleAttributes(
                "uid-123", "John Driver",
                "john@gmail.com", "https://photo.google.com/pic.jpg"
            );
            var userInfo = new GoogleOAuth2UserInfo(attrs);

            assertThat(userInfo.getImageUrl())
                .isEqualTo("https://photo.google.com/pic.jpg");
        }

        @Test
        @DisplayName("Should return null when 'picture' attribute is missing")
        void getImageUrl_missingPicture_shouldReturnNull() {
            var attrs = Map.<String, Object>of(
                "sub",   "uid-123",
                "name",  "John Driver",
                "email", "john@gmail.com"
            );
            var userInfo = new GoogleOAuth2UserInfo(attrs);

            assertThat(userInfo.getImageUrl()).isNull();
        }

        @Test
        @DisplayName("Should handle different Google user IDs correctly")
        void getId_differentUsers_shouldReturnCorrectId() {
            var attrsUser1 = buildGoogleAttributes(
                "uid-AAA", "User One", "one@gmail.com", "");
            var attrsUser2 = buildGoogleAttributes(
                "uid-BBB", "User Two", "two@gmail.com", "");

            var info1 = new GoogleOAuth2UserInfo(attrsUser1);
            var info2 = new GoogleOAuth2UserInfo(attrsUser2);

            assertThat(info1.getId()).isNotEqualTo(info2.getId());
            assertThat(info1.getId()).isEqualTo("uid-AAA");
            assertThat(info2.getId()).isEqualTo("uid-BBB");
        }
    }
}