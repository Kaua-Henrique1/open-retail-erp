package com.mega.erp.modules.sales.ports.input;

import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.dto.RespostaVendaDTO;

import java.util.UUID;

public interface CasoDeUsoCriarVenda {

    RespostaVendaDTO executar(
            RequisicaoVendaDTO requisicao,
            String chaveIdempotencia,
            UUID utilizadorId);
}
