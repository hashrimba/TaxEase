package com.taxease.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.taxease.auth.dto.LoginRequest;
import com.taxease.auth.dto.SignupRequest;
import com.taxease.auth.entity.User;
import com.taxease.auth.repository.RefreshTokenRepository;
import com.taxease.auth.repository.RevokedTokenRepository;
import com.taxease.auth.repository.UserRepository;
import com.taxease.auth.security.JwtProperties;
import com.taxease.auth.service.AuthService;
import com.taxease.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

class AuthServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-16T09:00:00Z");

    @Test
    void locksAccountAfterFifthConsecutiveFailure() {
        User user = new User("Asha Patel", "asha@example.com", "hash", "MH");
        setId(user, 1L);
        UserRepository users = org.mockito.Mockito.mock(UserRepository.class);
        PasswordEncoder passwords = org.mockito.Mockito.mock(PasswordEncoder.class);
        when(users.findByEmailForUpdate("asha@example.com")).thenReturn(Optional.of(user));
        when(passwords.matches("wrong-password", "hash")).thenReturn(false);
        AuthService service = service(users, passwords);

        for (int attempt = 1; attempt <= 5; attempt++) {
            ApiException exception = assertThrows(ApiException.class,
                    () -> service.login(new LoginRequest("ASHA@example.com", "wrong-password")));
            assertEquals(HttpStatus.UNAUTHORIZED, exception.status());
        }

        assertEquals(5, user.getFailedAttempts());
        assertEquals(NOW.plusSeconds(900), user.getLockedUntil());
        assertThrows(ApiException.class, () -> service.login(new LoginRequest("asha@example.com", "right-password")));
    }

    @Test
    void expiredLockIsClearedBeforeSuccessfulLogin() {
        User user = new User("Asha Patel", "asha@example.com", "hash", "MH");
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", 1L);
        for (int attempt = 0; attempt < 5; attempt++) {
            user.recordFailedAttempt(NOW.minusSeconds(901));
        }
        UserRepository users = org.mockito.Mockito.mock(UserRepository.class);
        PasswordEncoder passwords = org.mockito.Mockito.mock(PasswordEncoder.class);
        JwtEncoder encoder = org.mockito.Mockito.mock(JwtEncoder.class);
        when(users.findByEmailForUpdate("asha@example.com")).thenReturn(Optional.of(user));
        when(passwords.matches("right-password", "hash")).thenReturn(true);
        // A successful login reaches token creation. It is enough here to prove the lock is cleared first.
        when(encoder.encode(any())).thenThrow(new IllegalStateException("token creation reached"));
        AuthService service = new AuthService(users, org.mockito.Mockito.mock(RevokedTokenRepository.class),
                org.mockito.Mockito.mock(RefreshTokenRepository.class), passwords,
                encoder, new JwtProperties("01234567890123456789012345678901", 1800),
                Clock.fixed(NOW, ZoneOffset.UTC));

        assertThrows(IllegalStateException.class,
                () -> service.login(new LoginRequest("asha@example.com", "right-password")));
        assertEquals(0, user.getFailedAttempts());
        assertNull(user.getLockedUntil());
    }

    private AuthService service(UserRepository users, PasswordEncoder passwords) {
        return new AuthService(users, org.mockito.Mockito.mock(RevokedTokenRepository.class),
                org.mockito.Mockito.mock(RefreshTokenRepository.class), passwords,
                org.mockito.Mockito.mock(JwtEncoder.class),
                new JwtProperties("01234567890123456789012345678901", 1800), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void setId(User user, long id) {
        try {
            Field field = User.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
