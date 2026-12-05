package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.StatusVenda;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record RespostaVendaDTO(
        UUID id,
        @JsonProperty("customerId")
        UUID clienteId,
        @JsonProperty("items")
        List<ItemVendaDTO> itens,
        @JsonProperty("payments")
        List<PagamentoDTO> pagamentos,
        @JsonProperty("totalAmount")
        BigDecimal valorTotal,
        StatusVenda status,
        @JsonProperty("dataHoraVenda")
        LocalDateTime dataHoraVenda
) {}