package com.mega.erp.modules.sales.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemVendaDTO(
        @NotNull(message = "O ID do produto é obrigatório")
        @JsonProperty("productId")
        UUID itemId,

        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message = "A quantidade deve ser maior que zero")
        @Digits(integer = 11, fraction = 4, message = "A quantidade deve ter no máximo 4 casas decimais")
        @JsonProperty("quantity")
        BigDecimal quantidade
) {}