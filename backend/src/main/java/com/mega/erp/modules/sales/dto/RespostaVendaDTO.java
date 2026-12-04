package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.StatusVenda;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record RespostaVendaDTO(
        UUID id,
        UUID customerId,
        List<ItemVendaDTO> items,
        List<PagamentoDTO> payments,
        BigDecimal totalAmount,
        StatusVenda status,
        LocalDateTime createdAt
) {}