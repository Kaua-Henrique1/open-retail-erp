package com.mega.erp.modules.sales.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RequisicaoVendaDTO(
        @JsonProperty("customerId")
        UUID clienteId,

        @NotEmpty(message = "A venda deve conter pelo menos um produto")
        @JsonProperty("items")
        List<@NotNull(message = "O item da venda é obrigatório") @Valid ItemVendaDTO> itens,

        @NotEmpty(message = "A venda deve conter pelo menos um pagamento")
        @JsonProperty("payments")
        List<@NotNull(message = "O pagamento é obrigatório") @Valid PagamentoDTO> pagamentos,

        @PositiveOrZero @Digits(integer = 13, fraction = 2)
        @JsonProperty("discountAmount")
        BigDecimal descontos,

        @PositiveOrZero @Digits(integer = 13, fraction = 2)
        @JsonProperty("surchargeAmount")
        BigDecimal acrescimos
) {
    public RequisicaoVendaDTO(UUID clienteId, List<ItemVendaDTO> itens, List<PagamentoDTO> pagamentos) {
        this(clienteId, itens, pagamentos, null, null);
    }
}