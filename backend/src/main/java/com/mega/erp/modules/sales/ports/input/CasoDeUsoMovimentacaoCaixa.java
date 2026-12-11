package com.mega.erp.modules.sales.ports.input;

import com.mega.erp.modules.sales.dto.RequisicaoMovimentacaoCaixaDTO;
import com.mega.erp.modules.sales.dto.RespostaMovimentacaoCaixaDTO;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface CasoDeUsoMovimentacaoCaixa {

    RespostaMovimentacaoCaixaDTO registrar(
            UUID turnoId,
            RequisicaoMovimentacaoCaixaDTO requisicao,
            UUID utilizadorId,
            boolean administrador);

    Page<RespostaMovimentacaoCaixaDTO> listar(
            UUID turnoId,
            int pagina,
            int tamanho,
            UUID utilizadorId,
            boolean administrador);
}
