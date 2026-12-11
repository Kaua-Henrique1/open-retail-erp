package com.mega.erp.modules.sales.ports.input;

import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.dto.DetalheVendaDTO;
import com.mega.erp.modules.sales.dto.ResumoVendaDTO;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.UUID;

public interface CasoDeUsoConsultarVendas {

    DetalheVendaDTO buscarPorId(UUID vendaId, UUID utilizadorId, boolean administrador);

    Page<ResumoVendaDTO> listar(
            StatusVenda status,
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            UUID turnoId,
            int pagina,
            int tamanho,
            UUID utilizadorId,
            boolean administrador);
}
