package com.mega.erp.modules.stock.services;

import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.modules.stock.domain.EstoqueFilial;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.domain.MotivoOperacao;
import com.mega.erp.modules.stock.domain.MovimentacaoEstoque;
import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.domain.TipoMovimentacao;
import com.mega.erp.modules.stock.dto.RequisicaoProdutoDTO;
import com.mega.erp.modules.stock.dto.RespostaProdutoDTO;
import com.mega.erp.modules.stock.exception.CodigoBarrasJaCadastradoException;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoCadastrarProduto;
import com.mega.erp.modules.stock.ports.output.PortaReferenciasCatalogo;
import com.mega.erp.modules.stock.repository.RepositorioEstoqueFilial;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import com.mega.erp.modules.stock.repository.RepositorioMovimentacaoEstoque;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoCadastrarProdutoImpl implements CasoDeUsoCadastrarProduto {

    private static final String RESTRICAO_EAN = "uk_item_codigo_barras";

    private final PortaReferenciasCatalogo referencias;
    private final RepositorioItem repositorioItem;
    private final RepositorioEstoqueFilial repositorioEstoque;
    private final RepositorioMovimentacaoEstoque repositorioMovimentacao;

    @Override
    @Transactional
    public RespostaProdutoDTO executar(RequisicaoProdutoDTO requisicao, UUID utilizadorId) {
        boolean controlaEstoque = requisicao.stockControlled() == null
                ? requisicao.type() == TipoItem.PRODUTO
                : requisicao.stockControlled();
        boolean temSaldoInicial = requisicao.quantity() != null && requisicao.quantity().signum() > 0;
        validarReferencias(requisicao);

        if (temSaldoInicial && (!controlaEstoque || requisicao.branchId() == null)) {
            throw new UnprocessableEntityException("Saldo inicial exige controle de estoque e uma filial");
        }

        Item item = salvarItem(Item.builder()
                .companyId(requisicao.companyId())
                .categoryId(requisicao.categoryId())
                .type(requisicao.type().name())
                .name(requisicao.name().trim())
                .barcode(requisicao.barcode())
                .defaultSalePrice(requisicao.price())
                .stockControlled(controlaEstoque)
                .batchControlled(false)
                .weightedAverageCost(BigDecimal.ZERO)
                .minimumStock(requisicao.minQuantity() == null ? BigDecimal.ZERO : requisicao.minQuantity())
                .build());

        if (temSaldoInicial) {
            registrarSaldoInicial(item.getId(), requisicao.branchId(), requisicao.quantity(), utilizadorId);
        }

        return new RespostaProdutoDTO(item.getId(), item.getName(), item.getBarcode(), item.getDefaultSalePrice());
    }

    private void validarReferencias(RequisicaoProdutoDTO requisicao) {
        UUID empresaId = requisicao.companyId();
        if (!referencias.empresaExiste(empresaId)) {
            throw new EntityNotFoundException("Empresa não encontrada");
        }
        if (requisicao.categoryId() != null) {
            UUID empresaCategoria = referencias.buscarEmpresaDaCategoria(requisicao.categoryId())
                    .orElseThrow(() -> new EntityNotFoundException("Categoria não encontrada"));
            if (!empresaId.equals(empresaCategoria)) {
                throw new UnprocessableEntityException("A categoria deve pertencer à empresa do item");
            }
        }
        if (requisicao.branchId() != null) {
            UUID empresaFilial = referencias.buscarEmpresaDaFilial(requisicao.branchId())
                    .orElseThrow(() -> new EntityNotFoundException("Filial não encontrada"));
            if (!empresaId.equals(empresaFilial)) {
                throw new UnprocessableEntityException("A filial deve pertencer à empresa do item");
            }
        }
    }

    private Item salvarItem(Item item) {
        try {
            return repositorioItem.saveAndFlush(item);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violacao
                    && RESTRICAO_EAN.equals(violacao.getConstraintName())) {
                throw new CodigoBarrasJaCadastradoException(exception);
            }
            throw exception;
        }
    }

    private void registrarSaldoInicial(UUID itemId, UUID filialId, BigDecimal quantidade, UUID utilizadorId) {
        repositorioEstoque.save(EstoqueFilial.builder()
                .itemId(itemId)
                .branchId(filialId)
                .currentBalance(quantidade)
                .build());

        MovimentacaoEstoque movimento = MovimentacaoEstoque.builder()
                .itemId(itemId)
                .branchId(filialId)
                .userId(utilizadorId)
                .type(TipoMovimentacao.ENTRADA)
                .reason(MotivoOperacao.AJUSTE_INVENTARIO_ENTRADA)
                .unitValue(BigDecimal.ZERO)
                .apportionedTaxes(BigDecimal.ZERO)
                .dateTime(LocalDateTime.now(ZoneOffset.UTC))
                .build();
        movimento.applyMovement(BigDecimal.ZERO, quantidade);
        repositorioMovimentacao.save(movimento);
    }
}
