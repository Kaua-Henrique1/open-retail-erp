package com.mega.erp.modules.sales.dto;

import java.util.UUID;

public record RespostaTerminalCaixaDTO(
        UUID id,
        UUID filialId,
        String nomeIdentificador,
        String macAddressUuid,
        boolean ativo
) {
}
