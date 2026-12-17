package com.taxease.auth.service;

import com.taxease.auth.dto.LoginRequest;
import com.taxease.auth.dto.LoginResponse;
import com.taxease.auth.dto.SignupRequest;
import com.taxease.auth.dto.UserResponse;
import com.taxease.auth.entity.RevokedToken;
import com.taxease.auth.entity.User;
import com.taxease.auth.repository.RevokedTokenRepository;
import com.taxease.auth.repository.UserRepository;
import com.taxease.auth.security.JwtProperties;
import com.taxease.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final String INVALID_CREDENTIALS = "Invalid email or password";
    private final UserRepository users;
    private final RevokedTokenRepository revokedTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    public AuthService(UserRepository users, RevokedTokenRepository revokedTokens, PasswordEncoder passwordEncoder,
                       JwtEncoder jwtEncoder, JwtProperties jwtProperties, Clock clock) {
        this.users = users;
        this.revokedTokens = revokedTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
        this.clock = clock;
    }

    @Transactional
    public UserResponse signup(SignupRequest request) {
        String email = normaliseEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        User user = new User(request.fullName(), email, passwordEncoder.encode(request.password()),
                request.stateCode().trim().toUpperCase(Locale.ROOT));
        try {
            return UserResponse.from(users.saveAndFlush(user));
        } catch (org.springframework.dao.DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse login(LoginRequest request) {
        Instant now = clock.instant();
        User user = users.findByEmailForUpdate(normaliseEmail(request.email()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS));
        if (user.isLockedAt(now)) {
            throw new ApiException(HttpStatus.LOCKED, "Account is locked. Try again later");
        }
        if (user.getLockedUntil() != null) {
            user.clearLoginFailures();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.recordFailedAttempt(now);
            throw new ApiException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }
        user.clearLoginFailures();
        return new LoginResponse(createToken(user, now), "Bearer", jwtProperties.accessTokenSeconds(), UserResponse.from(user));
    }

    @Transactional
    public void logout(String tokenId, Instant expiresAt) {
        revokedTokens.deleteByExpiresAtBefore(clock.instant());
        if (tokenId != null && expiresAt != null && expiresAt.isAfter(clock.instant()) && !revokedTokens.existsById(tokenId)) {
            revokedTokens.save(new RevokedToken(tokenId, expiresAt));
        }
    }

    @Transactional(readOnly = true)
    public UserResponse profile(Long userId) {
        return UserResponse.from(users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User no longer exists")));
    }

    private String createToken(User user, Instant issuedAt) {
        Instant expiresAt = issuedAt.plusSeconds(jwtProperties.accessTokenSeconds());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("taxease")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(user.getId().toString())
                .id(UUID.randomUUID().toString())
                .claim("scope", "user")
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String normaliseEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
