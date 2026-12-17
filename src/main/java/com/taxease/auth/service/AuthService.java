package com.taxease.auth.service;

import com.taxease.auth.dto.LoginRequest;
import com.taxease.auth.dto.LoginResponse;
import com.taxease.auth.dto.RefreshRequest;
import com.taxease.auth.dto.SignupRequest;
import com.taxease.auth.dto.UserResponse;
import com.taxease.auth.entity.RefreshToken;
import com.taxease.auth.entity.RevokedToken;
import com.taxease.auth.entity.User;
import com.taxease.auth.repository.RefreshTokenRepository;
import com.taxease.auth.repository.RevokedTokenRepository;
import com.taxease.auth.repository.UserRepository;
import com.taxease.auth.security.JwtProperties;
import com.taxease.common.ApiException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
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
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserRepository users, RevokedTokenRepository revokedTokens, RefreshTokenRepository refreshTokens,
                       PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder, JwtProperties jwtProperties, Clock clock) {
        this.users = users;
        this.revokedTokens = revokedTokens;
        this.refreshTokens = refreshTokens;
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

    @RateLimiter(name = "login", fallbackMethod = "rateLimitFallback")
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
        return responseFor(user, now);
    }

    private LoginResponse rateLimitFallback(LoginRequest request, RequestNotPermitted exception) {
        throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many login attempts");
    }

    @Transactional
    public LoginResponse refresh(Long authenticatedUserId, Jwt currentAccessToken, RefreshRequest request) {
        Instant now = clock.instant();
        RefreshToken prior = refreshTokens.findByTokenHashForUpdate(hash(request.refreshToken()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
        if (!authenticatedUserId.equals(prior.getUserId())
                || !currentAccessToken.getId().equals(prior.getAccessId())
                || !prior.isUsableAt(now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }
        prior.markUsed(now);
        revokeAccessToken(currentAccessToken, now);
        User user = users.findById(authenticatedUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User no longer exists"));
        return responseFor(user, now);
    }

    @Transactional
    public void logout(String tokenId, Instant expiresAt) {
        Instant now = clock.instant();
        revokedTokens.deleteByExpiresAtBefore(now);
        refreshTokens.deleteByExpiresAtBefore(now);
        refreshTokens.invalidatePair(tokenId, now);
        if (tokenId != null && expiresAt != null && expiresAt.isAfter(now) && !revokedTokens.existsById(tokenId)) {
            revokedTokens.save(new RevokedToken(tokenId, expiresAt));
        }
    }

    @Transactional(readOnly = true)
    public UserResponse profile(Long userId) {
        return UserResponse.from(users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User no longer exists")));
    }

    private LoginResponse responseFor(User user, Instant now) {
        String accessId = UUID.randomUUID().toString();
        return new LoginResponse(createAccessToken(user, accessId, now), "Bearer", jwtProperties.accessTokenSeconds(),
                UserResponse.from(user), createRefreshToken(user.getId(), accessId, now));
    }

    private void revokeAccessToken(Jwt token, Instant now) {
        if (token.getId() != null && token.getExpiresAt() != null && token.getExpiresAt().isAfter(now)
                && !revokedTokens.existsById(token.getId())) {
            revokedTokens.save(new RevokedToken(token.getId(), token.getExpiresAt()));
        }
    }

    private String createAccessToken(User user, String accessId, Instant issuedAt) {
        Instant expiresAt = issuedAt.plusSeconds(jwtProperties.accessTokenSeconds());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("taxease")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(user.getId().toString())
                .id(accessId)
                .claim("scope", "user")
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String createRefreshToken(Long userId, String accessId, Instant now) {
        byte[] raw = new byte[32];
        secureRandom.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        refreshTokens.save(new RefreshToken(hash(token), userId, accessId, now.plusSeconds(jwtProperties.accessTokenSeconds())));
        return token;
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private String normaliseEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
