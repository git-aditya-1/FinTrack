package com.fintrack.dto;
import jakarta.validation.constraints.*;
public record PasswordRequest(@NotBlank String currentPassword,
        @NotBlank @Size(min=8,max=72) String newPassword, @NotBlank String confirmPassword) {
    @AssertTrue(message="New passwords must match")
    public boolean isMatching() { return newPassword != null && newPassword.equals(confirmPassword); }
}
