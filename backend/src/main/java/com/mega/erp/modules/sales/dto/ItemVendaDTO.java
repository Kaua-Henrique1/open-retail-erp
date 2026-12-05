package com.mega.erp.modules.sales.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemVendaDTO(
        @NotNull(message = "O ID do produto é obrigatório")
        @JsonProperty("productId")
        UUID itemId,

        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message = "A quantidade deve ser maior que zero")
        @JsonProperty("quantity")
        BigDecimal quantidade
) {}