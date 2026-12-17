package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.TipoMovimentacaoCaixa;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record RespostaMovimentacaoCaixaDTO(
        UUID id,
        UUID turnoId,
        UUID utilizadorId,
        TipoMovimentacaoCaixa tipo,
        BigDecimal valor,
        String justificativa,
        LocalDateTime dataHora
) {
}
