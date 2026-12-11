package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.TipoMovimentacaoCaixa;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RequisicaoMovimentacaoCaixaDTO(
        @NotNull TipoMovimentacaoCaixa tipo,
        @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal valor,
        @NotBlank @Size(max = 500) String justificativa
) {
}
