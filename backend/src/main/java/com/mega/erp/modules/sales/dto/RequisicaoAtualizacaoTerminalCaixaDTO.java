package com.mega.erp.modules.sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RequisicaoAtualizacaoTerminalCaixaDTO(
        @NotNull UUID filialId,
        @NotBlank @Size(max = 50) String nomeIdentificador,
        @Size(max = 100) String macAddressUuid
) {
}
