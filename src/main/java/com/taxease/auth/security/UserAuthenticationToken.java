package com.taxease.auth.security;

import java.util.Collection;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** Keeps the controller contract simple: @AuthenticationPrincipal Long userId. */
public final class UserAuthenticationToken extends AbstractAuthenticationToken {
    private final Long userId;
    private final Jwt jwt;

    public UserAuthenticationToken(Long userId, Jwt jwt, Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.userId = userId;
        this.jwt = jwt;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() { return jwt; }

    @Override
    public Object getPrincipal() { return userId; }
}
