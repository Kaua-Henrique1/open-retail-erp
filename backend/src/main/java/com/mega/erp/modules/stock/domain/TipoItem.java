package com.mega.erp.modules.stock.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;

@Schema(description = "Tipo do item no catálogo")
public enum TipoItem {

    PRODUTO("Produto", true),
    SERVICO("Serviço", false);

    private final String descricao;
    private final boolean controlaEstoquePorPadrao;

    TipoItem(String descricao, boolean controlaEstoquePorPadrao) {
        this.descricao = descricao;
        this.controlaEstoquePorPadrao = controlaEstoquePorPadrao;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isControlaEstoquePorPadrao() {
        return controlaEstoquePorPadrao;
    }

    public boolean isProduto() {
        return this == PRODUTO;
    }

    public boolean isServico() {
        return this == SERVICO;
    }

    @JsonCreator
    public static TipoItem fromString(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.trim().toUpperCase();
        return Arrays.stream(values())
                .filter(tipo -> tipo.name().equals(normalizado)
                        || tipo.descricao.equalsIgnoreCase(valor.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tipo de item inválido: '" + valor + "'. Valores aceitos: PRODUTO, SERVICO"));
    }
}