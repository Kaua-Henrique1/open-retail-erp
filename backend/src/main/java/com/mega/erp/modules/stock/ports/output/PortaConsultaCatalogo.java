package com.mega.erp.modules.stock.ports.output;

import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.dto.RespostaProdutoComSaldoDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface PortaConsultaCatalogo {

    Optional<Item> findByCodigoBarras(String codigoBarras);

    Page<RespostaProdutoComSaldoDTO> listarComSaldo(String padraoNome, String ean, UUID categoriaId,
                                                   String tipo, UUID filialId, boolean apenasComEstoque,
                                                   Pageable pageable);

    Optional<RespostaProdutoComSaldoDTO> buscarComSaldo(UUID id, UUID filialId);
}
