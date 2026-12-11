package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.StatusTurno;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record RespostaTurnoCaixaDTO(
        UUID id,
        UUID terminalId,
        UUID utilizadorId,
        LocalDateTime dataHoraAbertura,
        LocalDateTime dataHoraFechamento,
        BigDecimal saldoInicial,
        BigDecimal saldoCalculadoSistema,
        BigDecimal saldoDeclaradoOperador,
        StatusTurno status
) {
}
