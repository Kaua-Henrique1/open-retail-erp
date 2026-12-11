package com.mega.erp.modules.sales.ports.input;

import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoStatusVendaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.dto.RespostaVendaDTO;

import java.util.UUID;

public interface CasoDeUsoGerenciarVendaPendente {

    RespostaVendaDTO atualizar(
            UUID vendaId,
            RequisicaoVendaDTO requisicao,
            UUID utilizadorId,
            boolean administrador);

    RespostaVendaDTO transicionar(
            UUID vendaId,
            RequisicaoAtualizacaoStatusVendaDTO requisicao,
            UUID utilizadorId,
            boolean administrador);
}
