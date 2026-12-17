package com.taxease.auth.security;

import com.taxease.auth.repository.RevokedTokenRepository;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class RevokedTokenValidator implements OAuth2TokenValidator<Jwt> {
    private final RevokedTokenRepository repository;

    public RevokedTokenValidator(RevokedTokenRepository repository) {
        this.repository = repository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        String jti = token.getId();
        if (jti == null || jti.isBlank() || token.getExpiresAt() == null || token.getSubject() == null
                || !token.getSubject().matches("[1-9][0-9]{0,17}")) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Required token claims are missing", null));
        }
        if (repository.existsById(jti)) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token has been logged out", null));
        }
        return OAuth2TokenValidatorResult.success();
    }
}
