package com.mega.erp.modules.stock.ports.input;

import com.mega.erp.modules.stock.dto.RespostaProdutoDTO;
import jakarta.persistence.EntityNotFoundException;

public interface CasoDeUsoConsultaItem {

    /**
     * Busca um item pelo seu código de barras EAN.
     *
     * @throws EntityNotFoundException se nenhum item for encontrado para o EAN informado
     */
    RespostaProdutoDTO getProductByEan(String ean);
}
