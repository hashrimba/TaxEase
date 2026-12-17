package com.taxease.auth.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresInSeconds,
                            UserResponse user, String refreshToken) {
}
