package com.taxease.auth.dto;

import com.taxease.auth.entity.User;

public record UserResponse(Long id, String fullName, String email, String stateCode) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getStateCode());
    }
}
