package com.mega.erp.modules.sales.dto;

import com.mega.erp.modules.sales.domain.StatusVenda;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record DetalheVendaDTO(
        UUID id,
        UUID clienteId,
        UUID turnoId,
        StatusVenda status,
        BigDecimal valorBruto,
        BigDecimal descontos,
        BigDecimal acrescimos,
        BigDecimal valorLiquido,
        LocalDateTime dataHoraVenda,
        List<ItemVendaDTO> itens,
        List<PagamentoDTO> pagamentos,
        String statusFiscal,
        String chaveNfce,
        String protocoloAutorizacao,
        String reciboLote
) {
}
