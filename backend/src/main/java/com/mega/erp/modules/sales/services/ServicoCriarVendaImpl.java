package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BusinessValidationException;
import com.mega.erp.infra.exception.IdempotencyConflictException;
import com.mega.erp.modules.sales.domain.ItemVenda;
import com.mega.erp.modules.sales.domain.PagamentoVenda;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.ItemVendaDTO;
import com.mega.erp.modules.sales.dto.PagamentoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.dto.RespostaVendaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoCriarVenda;
import com.mega.erp.modules.sales.ports.output.PortaIdempotencia;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ServicoCriarVendaImpl implements CasoDeUsoCriarVenda {

    private final PortaIdempotencia portaIdempotencia;
    private final RepositorioVenda repositorioVenda;
    private final RepositorioTurnoCaixa repositorioTurnoCaixa;
    private final RepositorioItem repositorioItem;

    @Override
    @Transactional
    public RespostaVendaDTO executar(
            RequisicaoVendaDTO requisicao,
            String chaveIdempotencia,
            UUID utilizadorId) {
        if (portaIdempotencia.existe(chaveIdempotencia)) {
            throw new IdempotencyConflictException(
                    "A chave de idempotencia ja foi utilizada");
        }

        List<UUID> itemIds = requisicao.itens().stream()
                .map(ItemVendaDTO::itemId)
                .distinct()
                .toList();
        Map<UUID, Item> itensPorId = repositorioItem.findAllById(itemIds).stream()
                .collect(Collectors.toMap(Item::getId, item -> item));

        List<UUID> itensInexistentes = itemIds.stream()
                .filter(itemId -> !itensPorId.containsKey(itemId))
                .toList();
        if (!itensInexistentes.isEmpty()) {
            throw new EntityNotFoundException("Itens nao encontrados: " + itensInexistentes);
        }

        BigDecimal totalItens = BigDecimal.ZERO;
        Venda venda = Venda.builder()
                .clienteId(requisicao.clienteId())
                .status(StatusVenda.PENDENTE)
                .descontos(BigDecimal.ZERO)
                .acrescimos(BigDecimal.ZERO)
                .dataHoraVenda(LocalDateTime.now())
                .build();

        for (ItemVendaDTO itemRequisicao : requisicao.itens()) {
            Item item = itensPorId.get(itemRequisicao.itemId());
            BigDecimal precoPraticado = item.getDefaultSalePrice();
            BigDecimal valorTotalItem = itemRequisicao.quantidade().multiply(precoPraticado);

            venda.adicionarItem(ItemVenda.builder()
                    .itemId(item.getId())
                    .quantidade(itemRequisicao.quantidade())
                    .precoUnitarioTabela(item.getDefaultSalePrice())
                    .precoPraticado(precoPraticado)
                    .valorTotalItem(valorTotalItem)
                    .build());
            totalItens = totalItens.add(valorTotalItem);
        }

        BigDecimal totalPagamentos = requisicao.pagamentos().stream()
                .map(PagamentoDTO::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalPagamentos.compareTo(totalItens) < 0) {
            throw new BusinessValidationException(
                    "O valor dos pagamentos deve ser igual ou maior que o valor total dos itens");
        }

        for (PagamentoDTO pagamentoRequisicao : requisicao.pagamentos()) {
            venda.adicionarPagamento(PagamentoVenda.builder()
                    .formaPagamento(pagamentoRequisicao.formaPagamento())
                    .valorPago(pagamentoRequisicao.valor())
                    .build());
        }

        List<TurnoCaixa> turnosAbertos = repositorioTurnoCaixa.findByUserIdAndStatus(
                utilizadorId,
                StatusTurno.ABERTO);
        if (turnosAbertos.isEmpty()) {
            throw new BusinessValidationException(
                    "O utilizador autenticado nao possui um turno de caixa aberto");
        }
        if (turnosAbertos.size() > 1) {
            throw new BusinessValidationException(
                    "O utilizador autenticado possui mais de um turno de caixa aberto");
        }

        venda.setTurnoCaixa(turnosAbertos.get(0));
        venda.setValorBruto(totalItens);
        venda.setValorLiquido(totalItens);
        Venda vendaSalva = repositorioVenda.save(venda);
        portaIdempotencia.salvar(chaveIdempotencia);

        return mapear(vendaSalva);
    }

    private RespostaVendaDTO mapear(Venda venda) {
        List<ItemVendaDTO> itens = venda.getItens().stream()
                .map(item -> new ItemVendaDTO(item.getItemId(), item.getQuantidade()))
                .toList();
        List<PagamentoDTO> pagamentos = venda.getPagamentos().stream()
                .map(pagamento -> new PagamentoDTO(
                        pagamento.getFormaPagamento(),
                        pagamento.getValorPago()))
                .toList();

        return new RespostaVendaDTO(
                venda.getId(),
                venda.getClienteId(),
                itens,
                pagamentos,
                venda.getValorLiquido(),
                venda.getStatus(),
                venda.getDataHoraVenda());
    }
}
