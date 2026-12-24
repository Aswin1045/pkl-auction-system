package com.pklauction.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, max = 100) String password,
        String role,
        Long teamId
    ) {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record AuthResponse(
        String token,
        Long userId,
        String fullName,
        String email,
        List<String> roles,
        Long teamId,
        String teamName
    ) {}

    public record UserSummary(
        Long id,
        String fullName,
        String email,
        List<String> roles,
        Long teamId,
        String teamName
    ) {}
}

