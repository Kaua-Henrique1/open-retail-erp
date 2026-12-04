package com.mega.erp.modules.stock.dto.writeoff;

import com.mega.erp.modules.stock.domain.MotivoBaixa;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

@Schema(description = "Dados para registrar uma baixa manual de estoque")
public record RequisicaoBaixaEstoqueDTO(
        @NotNull
        @Schema(description = "UUID do produto a ser baixado")
        UUID productId,

        @NotNull
        @Positive
        @Schema(description = "Quantidade a baixar", example = "1")
        Integer quantity,

        @NotNull
        @Schema(description = "Motivo específico da baixa")
        MotivoBaixa reason,

        @Schema(description = "UUID da filial; opcional quando houver apenas um saldo aplicável")
        UUID branchId
) {
}
