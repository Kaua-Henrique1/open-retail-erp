package com.mega.erp.modules.stock.services;

import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.modules.stock.domain.EstoqueFilial;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.domain.MotivoOperacao;
import com.mega.erp.modules.stock.domain.MovimentacaoEstoque;
import com.mega.erp.modules.stock.domain.TipoMovimentacao;
import com.mega.erp.modules.stock.dto.writeoff.RequisicaoBaixaEstoqueDTO;
import com.mega.erp.modules.stock.dto.writeoff.RespostaBaixaEstoqueDTO;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoBaixaEstoque;
import com.mega.erp.modules.stock.repository.RepositorioEstoqueFilial;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import com.mega.erp.modules.stock.repository.RepositorioMovimentacaoEstoque;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoBaixaEstoqueImpl implements CasoDeUsoBaixaEstoque {

    private final RepositorioItem itemRepository;
    private final RepositorioEstoqueFilial estoqueFilialRepository;
    private final RepositorioMovimentacaoEstoque movimentacaoEstoqueRepository;

    @Override
    @Transactional
    public RespostaBaixaEstoqueDTO execute(RequisicaoBaixaEstoqueDTO request, UUID userId) {
        Item item = itemRepository.findById(request.productId())
                .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado"));

        if (!Boolean.TRUE.equals(item.getStockControlled())) {
            throw new UnprocessableEntityException("O item não controla estoque");
        }
        if (request.quantity() == null || request.quantity() <= 0) {
            throw new UnprocessableEntityException("A quantidade da baixa deve ser maior que zero");
        }
        if (request.reason() == null) {
            throw new UnprocessableEntityException("O motivo da baixa é obrigatório");
        }

        EstoqueFilial estoque = resolveEstoque(request.productId(), request.branchId());
        BigDecimal saldoAnterior = estoque.getCurrentBalance() != null
                ? estoque.getCurrentBalance()
                : BigDecimal.ZERO;
        BigDecimal quantidade = BigDecimal.valueOf(request.quantity());

        if (quantidade.compareTo(saldoAnterior) > 0) {
            throw new UnprocessableEntityException(
                    "Saldo insuficiente. Quantidade solicitada: " + quantidade
                            + "; saldo atual: " + saldoAnterior);
        }

        BigDecimal novoSaldo = saldoAnterior.subtract(quantidade);
        estoque.setCurrentBalance(novoSaldo);
        estoqueFilialRepository.save(estoque);

        LocalDateTime timestamp = LocalDateTime.now(ZoneId.of("UTC"));
        MovimentacaoEstoque movimentacao = MovimentacaoEstoque.builder()
                .branchId(estoque.getBranchId())
                .itemId(item.getId())
                .userId(userId)
                .type(TipoMovimentacao.SAIDA)
                .reason(MotivoOperacao.PERDA_AVARIA)
                .motivoBaixa(request.reason())
                .quantity(quantidade)
                .previousBalance(saldoAnterior)
                .currentBalance(novoSaldo)
                .unitValue(item.getDefaultSalePrice() != null
                        ? item.getDefaultSalePrice()
                        : BigDecimal.ZERO)
                .apportionedTaxes(BigDecimal.ZERO)
                .dateTime(timestamp)
                .build();
        movimentacao = movimentacaoEstoqueRepository.save(movimentacao);

        return new RespostaBaixaEstoqueDTO(
                movimentacao.getId(),
                item.getId(),
                estoque.getBranchId(),
                request.quantity(),
                saldoAnterior,
                novoSaldo,
                request.reason(),
                userId,
                timestamp
        );
    }

    private EstoqueFilial resolveEstoque(UUID itemId, UUID branchId) {
        if (branchId != null) {
            return estoqueFilialRepository.findByBranchIdAndItemId(branchId, itemId)
                    .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado"));
        }

        List<EstoqueFilial> estoques = estoqueFilialRepository.findByItemId(itemId);
        if (estoques.isEmpty()) {
            throw new EntityNotFoundException("Produto não encontrado");
        }
        if (estoques.size() > 1) {
            throw new UnprocessableEntityException(
                    "A baixa é ambígua; informe o UUID da filial");
        }
        return estoques.get(0);
    }
}
