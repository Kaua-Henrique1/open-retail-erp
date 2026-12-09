package com.mega.erp.modules.sales.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record RequisicaoVendaDTO(
        @JsonProperty("customerId")
        UUID clienteId,

        @NotEmpty(message = "A venda deve conter pelo menos um produto")
        @Valid
        @JsonProperty("items")
        List<ItemVendaDTO> itens,

        @NotEmpty(message = "A venda deve conter pelo menos um pagamento")
        @Valid
        @JsonProperty("payments")
        List<PagamentoDTO> pagamentos
) {}