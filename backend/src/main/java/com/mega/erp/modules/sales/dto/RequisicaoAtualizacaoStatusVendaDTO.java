package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.StatusVenda;
import jakarta.validation.constraints.NotNull;

public record RequisicaoAtualizacaoStatusVendaDTO(
        @NotNull(message = "O novo status é obrigatório")
        StatusVenda status
) {}