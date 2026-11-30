package com.mega.erp.infra.security.dto;

import com.mega.erp.infra.security.entity.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RegisterRequestDTO(
        @NotBlank @Email String email,
        @NotBlank String password,
        @NotNull Perfil role
) {
}
