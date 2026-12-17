package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.StatusVenda;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ResumoVendaDTO(
        UUID id,
        StatusVenda status,
        BigDecimal valorTotal,
        LocalDateTime dataHoraVenda,
        UUID turnoId
) {
}
