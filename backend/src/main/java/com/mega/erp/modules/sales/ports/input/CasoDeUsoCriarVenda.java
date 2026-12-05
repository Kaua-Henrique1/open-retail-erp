package com.mega.erp.modules.sales.ports.input;

import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.dto.RespostaVendaDTO;

public interface CasoDeUsoCriarVenda {

    RespostaVendaDTO executar(RequisicaoVendaDTO requisicao, String chaveIdempotencia);
}
