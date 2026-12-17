package com.mega.erp.modules.stock.dto;

import com.mega.erp.modules.stock.domain.TipoItem;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Dados de cadastro do item e, opcionalmente, do saldo inicial")
public record RequisicaoProdutoDTO(
        @NotNull
        @Schema(description = "UUID da empresa do item")
        UUID companyId,

        @NotNull
        TipoItem type,

        @NotBlank @Size(max = 150)
        @Schema(example = "Arroz tipo 1")
        String name,

        @Pattern(regexp = "[0-9]{8}|[0-9]{13}")
        @Schema(description = "EAN-8 ou EAN-13 opcional, único em todo o catálogo", example = "7891234567890")
        String barcode,

        @NotNull @Positive @Digits(integer = 11, fraction = 4)
        @Schema(description = "Preço unitário de venda", example = "29.90")
        BigDecimal price,

        @PositiveOrZero @Digits(integer = 11, fraction = 4)
        @Schema(description = "Saldo inicial. Omissão ou zero cadastra somente o item", example = "50")
        BigDecimal quantity,

        @PositiveOrZero @Digits(integer = 7, fraction = 3)
        @Schema(description = "Quantidade mínima para alerta de reposição", example = "5")
        BigDecimal minQuantity,

        @Schema(description = "UUID da categoria, quando informada, pertencente à empresa do item")
        UUID categoryId,

        @Schema(description = "UUID da filial da mesma empresa. Obrigatório para saldo inicial positivo")
        UUID branchId,

        @Schema(description = "Controle de estoque. Quando omitido, ativo para PRODUTO e desativado para SERVICO")
        Boolean stockControlled
) {
}
