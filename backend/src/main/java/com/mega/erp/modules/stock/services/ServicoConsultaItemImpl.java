package com.mega.erp.modules.stock.services;

import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.dto.RespostaProdutoDTO;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoConsultaItem;
import com.mega.erp.modules.stock.repository.RepositorioConsultaItem;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicoConsultaItemImpl implements CasoDeUsoConsultaItem {

    private final RepositorioConsultaItem itemQueryRepository;

    public ServicoConsultaItemImpl(RepositorioConsultaItem itemQueryRepository) {
        this.itemQueryRepository = itemQueryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public RespostaProdutoDTO getProductByEan(String ean) {
        Item item = itemQueryRepository.findByCodigoBarras(ean)
                .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado"));

        return new RespostaProdutoDTO(
                item.getId(),
                item.getName(),
                item.getBarcode(),
                item.getDefaultSalePrice()
        );
    }
}
