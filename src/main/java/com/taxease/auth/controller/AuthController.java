package com.taxease.auth.controller;

import com.taxease.auth.dto.LoginRequest;
import com.taxease.auth.dto.LoginResponse;
import com.taxease.auth.dto.RefreshRequest;
import com.taxease.auth.dto.SignupRequest;
import com.taxease.auth.dto.UserResponse;
import com.taxease.auth.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    @SecurityRequirements
    public ResponseEntity<UserResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(request));
    }

    @PostMapping("/login")
    @SecurityRequirements
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public LoginResponse refresh(@AuthenticationPrincipal Long userId, Authentication authentication,
                                 @Valid @RequestBody RefreshRequest request) {
        return authService.refresh(userId, (Jwt) authentication.getCredentials(), request);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        org.springframework.security.oauth2.jwt.Jwt jwt =
                (org.springframework.security.oauth2.jwt.Jwt) authentication.getCredentials();
        authService.logout(jwt.getId(), jwt.getExpiresAt());
        return ResponseEntity.noContent().build();
    }
}
