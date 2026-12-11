package com.mega.erp.modules.sales.dto;

import jakarta.validation.constraints.NotNull;

public record RequisicaoAtivoTerminalCaixaDTO(
        @NotNull Boolean ativo
) {
}
