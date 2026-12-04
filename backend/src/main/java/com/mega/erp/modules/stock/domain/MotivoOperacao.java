package com.mega.erp.modules.stock.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MotivoOperacao {

    COMPRA("Entrada por Compra / NF-e", TipoMovimentacao.ENTRADA),
    DEVOLUCAO_CLIENTE("Devolução de Cliente", TipoMovimentacao.ENTRADA),
    AJUSTE_INVENTARIO_ENTRADA("Ajuste de Inventário (Positivo)", TipoMovimentacao.ENTRADA),

    VENDA("Saída por Venda / NFC-e", TipoMovimentacao.SAIDA),
    PERDA_AVARIA("Perda ou Avaria", TipoMovimentacao.SAIDA),
    TRANSFERENCIA_SAIDA("Transferência entre Filiais", TipoMovimentacao.SAIDA),
    AJUSTE_INVENTARIO_SAIDA("Ajuste de Inventário (Negativo)", TipoMovimentacao.SAIDA);

    private final String description;
    private final TipoMovimentacao defaultMovementType;

    public boolean isValidFor(TipoMovimentacao movementType) {
        return this.defaultMovementType == movementType;
    }
}