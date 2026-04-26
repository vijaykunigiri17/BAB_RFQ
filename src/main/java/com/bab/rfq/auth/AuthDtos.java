package com.bab.rfq.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank String name,
            @NotNull Role role
    ) {}

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {}

    public record AuthResponse(
            String token,
            long userId,
            String email,
            String name,
            Role role
    ) {}

    public record MeResponse(
            long userId,
            String email,
            String name,
            Role role
    ) {}

    private AuthDtos() {}
}
