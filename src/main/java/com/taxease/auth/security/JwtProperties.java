package com.taxease.auth.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "taxease.jwt")
public record JwtProperties(String secret, long accessTokenSeconds) {
    public JwtProperties {
        if (accessTokenSeconds <= 0) {
            accessTokenSeconds = 1800;
        }
    }
}
