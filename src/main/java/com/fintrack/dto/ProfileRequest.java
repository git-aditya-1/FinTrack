package com.fintrack.dto;
import jakarta.validation.constraints.*;
public record ProfileRequest(@NotBlank @Size(max=80) String firstName,
                             @NotBlank @Size(max=80) String lastName,
                             @NotBlank @Email @Size(max=254) String email) {}
