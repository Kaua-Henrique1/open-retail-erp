package com.mega.erp.infra.security.dto;

import java.util.UUID;

public record LoginResponseDTO(
        String accessToken,
        String tokenType,
        long expiresIn,
        UUID userId,
        String role
) {
}
