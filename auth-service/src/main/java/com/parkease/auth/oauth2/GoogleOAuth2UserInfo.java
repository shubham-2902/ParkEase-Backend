package com.parkease.auth.oauth2;

import java.util.Map;

/**
 * Extracts user info from Google's OAuth2 userinfo response.
 *
 * Google returns:
 *   sub   → unique user ID
 *   name  → full name
 *   email → email address
 *   picture → profile picture URL
 */
public class GoogleOAuth2UserInfo extends OAuth2UserInfo {

    public GoogleOAuth2UserInfo(Map<String, Object> attributes) {
        super(attributes);
    }

    @Override
    public String getId() {
        // "sub" is Google's unique identifier for the user
        return (String) attributes.get("sub");
    }

    @Override
    public String getName() {
        return (String) attributes.get("name");
    }

    @Override
    public String getEmail() {
        return (String) attributes.get("email");
    }

    @Override
    public String getImageUrl() {
        return (String) attributes.get("picture");
    }
}