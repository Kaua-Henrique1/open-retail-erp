package com.mega.erp.modules.stock.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@Schema(description = "Motivo da baixa manual de estoque")
public enum MotivoBaixa {

    AVARIADO("Produto avariado"),
    VENCIDO("Produto vencido"),
    PERDA("Perda ou extravio"),
    FURTO("Furto ou roubo");

    private final String descricao;
}