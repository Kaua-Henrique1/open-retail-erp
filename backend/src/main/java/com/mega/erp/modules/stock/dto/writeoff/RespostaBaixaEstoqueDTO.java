package com.mega.erp.modules.stock.dto.writeoff;

import com.mega.erp.modules.stock.domain.MotivoBaixa;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Resumo da baixa manual registrada no estoque")
public record RespostaBaixaEstoqueDTO(
        UUID movementId,
        UUID productId,
        UUID branchId,
        Integer quantity,
        BigDecimal previousBalance,
        BigDecimal newBalance,
        MotivoBaixa reason,
        UUID userId,
        LocalDateTime createdAt
) {
}
