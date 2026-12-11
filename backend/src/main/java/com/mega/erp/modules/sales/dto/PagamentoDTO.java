package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.FormaPagamento;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Digits;
import java.math.BigDecimal;

public record PagamentoDTO(
        @NotNull(message = "O método de pagamento é obrigatório")
        @JsonProperty("method")
        FormaPagamento formaPagamento,

        @NotNull(message = "O valor do pagamento é obrigatório")
        @Positive(message = "O valor do pagamento deve ser maior que zero")
        @Digits(integer = 13, fraction = 2, message = "O valor deve ter no máximo 2 casas decimais")
        @JsonProperty("amount")
        BigDecimal valor
) {}