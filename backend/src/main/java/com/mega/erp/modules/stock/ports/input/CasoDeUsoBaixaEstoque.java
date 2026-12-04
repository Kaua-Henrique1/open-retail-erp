package com.mega.erp.modules.stock.ports.input;

import com.mega.erp.modules.stock.dto.writeoff.RequisicaoBaixaEstoqueDTO;
import com.mega.erp.modules.stock.dto.writeoff.RespostaBaixaEstoqueDTO;

import java.util.UUID;

public interface CasoDeUsoBaixaEstoque {

    RespostaBaixaEstoqueDTO execute(RequisicaoBaixaEstoqueDTO request, UUID userId);
}
