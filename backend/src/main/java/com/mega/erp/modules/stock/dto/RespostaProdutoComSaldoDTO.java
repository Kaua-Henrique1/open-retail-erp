package com.mega.erp.modules.stock.dto;

import com.mega.erp.modules.stock.domain.UnidadeMedida;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Dados de catálogo do item e seu saldo atual")
public record RespostaProdutoComSaldoDTO(
        UUID id,
        String nome,
        String codigoBarras,
        String sku,
        String marca,
        @Schema(allowableValues = {"PRODUTO", "SERVICO"})
        String tipo,
        BigDecimal precoVendaPadrao,
        UUID categoriaId,
        String categoriaNome,
        UnidadeMedida unidadeMedida,
        Boolean controlaEstoque,
        @Schema(description = "Saldo da filial solicitada ou soma dos saldos de todas as filiais",
                example = "12.5000")
        BigDecimal saldoAtual
) {
}
