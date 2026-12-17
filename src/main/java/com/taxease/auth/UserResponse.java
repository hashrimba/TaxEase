package com.taxease.auth;

public record UserResponse(Long id, String fullName, String email, String stateCode) {
    static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getStateCode());
    }
}
