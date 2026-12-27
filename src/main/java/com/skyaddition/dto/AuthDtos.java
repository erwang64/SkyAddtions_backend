package com.skyaddition.dto;

import jakarta.validation.constraints.NotBlank;

public class AuthDtos {

    public record LoginRequest(
            @NotBlank(message = "L'identifiant est requis") String username,
            @NotBlank(message = "Le mot de passe est requis") String password
    ) {}

    public record AuthResponse(
            String token,
            String username
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Le mot de passe actuel est requis") String currentPassword,
            @NotBlank(message = "Le nouveau mot de passe est requis") String newPassword
    ) {}
}
