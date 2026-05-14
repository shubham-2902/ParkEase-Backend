package com.parkease.auth.oauth2;

import java.util.Map;

/**
 * Abstract base for extracting user info from any OAuth2 provider.
 * Add GitHub, Facebook etc. by extending this class.
 */
public abstract class OAuth2UserInfo {

    protected Map<String, Object> attributes;

    public OAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    public abstract String getId();
    public abstract String getName();
    public abstract String getEmail();
    public abstract String getImageUrl();
}