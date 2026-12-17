package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.StatusVenda;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequisicaoAtualizacaoStatusVendaDTO(
        @NotNull(message = "O novo status é obrigatório")
        StatusVenda status,

        @Size(max = 500)
        @JsonProperty("reason")
        String motivo
) {}