package com.mega.erp.modules.stock.ports.input;

import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.dto.RespostaProdutoComSaldoDTO;
import com.mega.erp.modules.stock.dto.RespostaProdutoDTO;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface CasoDeUsoConsultaItem {

    /**
     * Busca um item pelo seu código de barras EAN.
     *
     * @throws EntityNotFoundException se nenhum item for encontrado para o EAN informado
     */
    RespostaProdutoDTO getProductByEan(String ean);

    Page<RespostaProdutoComSaldoDTO> listarProdutos(String nome, String ean, UUID categoriaId, TipoItem tipo,
                                                   UUID filialId, Boolean apenasComEstoque, Pageable pageable);

    RespostaProdutoComSaldoDTO buscarProdutoPorId(UUID id, UUID filialId);
}
