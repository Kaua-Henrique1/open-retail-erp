package com.mega.erp.modules.sales.ports.input;

import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.dto.RequisicaoAberturaTurnoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoFechamentoTurnoDTO;
import com.mega.erp.modules.sales.dto.RespostaTurnoCaixaDTO;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.UUID;

public interface CasoDeUsoTurnoCaixa {

    RespostaTurnoCaixaDTO abrir(RequisicaoAberturaTurnoDTO requisicao, UUID utilizadorId);

    Page<RespostaTurnoCaixaDTO> listar(
            StatusTurno status,
            UUID terminalId,
            UUID operadorId,
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            int pagina,
            int tamanho,
            UUID utilizadorAutenticadoId,
            boolean administrador);

    RespostaTurnoCaixaDTO buscar(UUID turnoId, UUID utilizadorId, boolean administrador);

    RespostaTurnoCaixaDTO fechar(
            UUID turnoId,
            RequisicaoFechamentoTurnoDTO requisicao,
            UUID utilizadorId,
            boolean administrador);
}
