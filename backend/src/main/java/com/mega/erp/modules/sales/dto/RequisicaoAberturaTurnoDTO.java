package com.mega.erp.modules.sales.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

public record RequisicaoAberturaTurnoDTO(
        @NotNull UUID terminalId,
        @NotNull
        @PositiveOrZero
        @Digits(integer = 13, fraction = 2)
        BigDecimal saldoInicial
) {
}
