package com.mega.erp.modules.stock.ports.input;

import com.mega.erp.modules.stock.dto.RequisicaoProdutoDTO;
import com.mega.erp.modules.stock.dto.RespostaProdutoDTO;

import java.util.UUID;

public interface CasoDeUsoCadastrarProduto {

    RespostaProdutoDTO executar(RequisicaoProdutoDTO requisicao, UUID utilizadorId);
}
