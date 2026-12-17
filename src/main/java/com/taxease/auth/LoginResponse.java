package com.taxease.auth;

public record LoginResponse(String accessToken, String tokenType, long expiresInSeconds, UserResponse user) {
}
