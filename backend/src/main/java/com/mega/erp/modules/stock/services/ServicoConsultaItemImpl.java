package com.mega.erp.modules.stock.services;

import com.mega.erp.infra.exception.BadRequestException;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.dto.RespostaProdutoComSaldoDTO;
import com.mega.erp.modules.stock.dto.RespostaProdutoDTO;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoConsultaItem;
import com.mega.erp.modules.stock.ports.output.PortaConsultaCatalogo;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ServicoConsultaItemImpl implements CasoDeUsoConsultaItem {

    private static final Map<String, String> CAMPOS_DE_ORDENACAO = Map.of(
            "id", "id", "nome", "name", "codigoBarras", "barcode", "sku", "sku",
            "marca", "brand", "tipo", "type", "precoVendaPadrao", "defaultSalePrice", "categoriaId", "categoryId");

    private final PortaConsultaCatalogo consultaCatalogo;

    public ServicoConsultaItemImpl(PortaConsultaCatalogo consultaCatalogo) {
        this.consultaCatalogo = consultaCatalogo;
    }

    @Override
    public RespostaProdutoDTO getProductByEan(String ean) {
        Item item = consultaCatalogo.findByCodigoBarras(ean)
                .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado"));

        return new RespostaProdutoDTO(
                item.getId(),
                item.getName(),
                item.getBarcode(),
                item.getDefaultSalePrice()
        );
    }

    @Override
    public Page<RespostaProdutoComSaldoDTO> listarProdutos(String nome, String ean, UUID categoriaId, TipoItem tipo,
                                                          UUID filialId, Boolean apenasComEstoque, Pageable pageable) {
        String padraoNome = nome == null || nome.isBlank() ? null
                : "%" + nome.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        return consultaCatalogo.listarComSaldo(padraoNome, ean, categoriaId, tipo == null ? null : tipo.name(),
                filialId, Boolean.TRUE.equals(apenasComEstoque), comOrdenacaoDoCatalogo(pageable));
    }

    @Override
    public RespostaProdutoComSaldoDTO buscarProdutoPorId(UUID id, UUID filialId) {
        return consultaCatalogo.buscarComSaldo(id, filialId)
                .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado"));
    }

    private static Pageable comOrdenacaoDoCatalogo(Pageable pageable) {
        Sort ordenacao = pageable.getSortOr(Sort.by("nome"));
        Sort ordenacaoPersistencia = Sort.by(ordenacao.stream().map(ordem -> {
            String campo = CAMPOS_DE_ORDENACAO.get(ordem.getProperty());
            if (campo == null) {
                throw new BadRequestException("Campo de ordenação inválido: " + ordem.getProperty());
            }
            return ordem.withProperty(campo);
        }).toList());
        if (ordenacaoPersistencia.getOrderFor("id") == null) {
            ordenacaoPersistencia = ordenacaoPersistencia.and(Sort.by("id"));
        }
        return pageable.isPaged()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ordenacaoPersistencia)
                : Pageable.unpaged(ordenacaoPersistencia);
    }
}
