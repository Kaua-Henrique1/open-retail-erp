package com.mega.erp.modules.sales.ports.input;

import com.mega.erp.modules.sales.dto.RequisicaoAtivoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RespostaTerminalCaixaDTO;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface CasoDeUsoTerminalCaixa {

    Page<RespostaTerminalCaixaDTO> listar(UUID filialId, Boolean ativo, int pagina, int tamanho);

    RespostaTerminalCaixaDTO buscar(UUID terminalId);

    RespostaTerminalCaixaDTO criar(RequisicaoTerminalCaixaDTO requisicao);

    RespostaTerminalCaixaDTO atualizar(
            UUID terminalId,
            RequisicaoAtualizacaoTerminalCaixaDTO requisicao);

    RespostaTerminalCaixaDTO definirAtivo(UUID terminalId, RequisicaoAtivoTerminalCaixaDTO requisicao);
}
