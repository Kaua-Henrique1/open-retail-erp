package com.mega.erp.infra.security.entity;

import java.util.Locale;

public enum Perfil {
    ADMIN,
    STOCKIST,
    CAIXA;

    public String authority() {
        return "ROLE_" + name();
    }

    public static Perfil fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("O perfil de acesso do utilizador está vazio");
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }
        return Perfil.valueOf(normalized);
    }
}
