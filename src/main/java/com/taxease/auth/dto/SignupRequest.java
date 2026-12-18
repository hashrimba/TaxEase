package com.taxease.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.taxease.common.StateCode;
import java.nio.charset.StandardCharsets;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72)
        @Pattern(regexp = "(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+",
                message = "must contain a letter, a digit and a special character") String password,
        @NotBlank @StateCode String stateCode) {
    public SignupRequest {
        fullName = fullName == null ? null : fullName.trim();
        email = email == null ? null : email.trim();
        stateCode = stateCode == null ? null : stateCode.trim();
    }

    @JsonIgnore
    @AssertTrue(message = "must contain 3 to 50 characters after trimming")
    public boolean isFullNameLengthValid() {
        return fullName == null || (fullName.length() >= 3 && fullName.length() <= 50);
    }

    @JsonIgnore
    @AssertTrue(message = "must be at most 72 UTF-8 bytes")
    public boolean isPasswordWithinBcryptLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
