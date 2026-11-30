package com.mega.erp.infra.security.dto;

import java.util.UUID;

public record RegisterResponseDTO(
        UUID userId,
        String email,
        String role
) {
}
