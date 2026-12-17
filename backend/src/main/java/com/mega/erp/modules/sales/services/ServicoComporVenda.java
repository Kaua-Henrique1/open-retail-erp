package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BusinessValidationException;
import com.mega.erp.modules.sales.domain.ItemVenda;
import com.mega.erp.modules.sales.domain.PagamentoVenda;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.ItemVendaDTO;
import com.mega.erp.modules.sales.dto.PagamentoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.ports.output.PortaReferenciaVenda;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ServicoComporVenda {

    private final PortaReferenciaVenda portaReferenciaVenda;
    private final RepositorioItem repositorioItem;

    public void aplicar(RequisicaoVendaDTO requisicao, Venda venda) {
        if (requisicao.clienteId() != null
                && !portaReferenciaVenda.clienteExiste(requisicao.clienteId())) {
            throw new EntityNotFoundException("Cliente nao encontrado");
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

        BigDecimal totalBruto = BigDecimal.ZERO;
        venda.getItens().clear();
        for (ItemVendaDTO itemRequisicao : requisicao.itens()) {
            Item item = itensPorId.get(itemRequisicao.itemId());
            BigDecimal precoPraticado = item.getDefaultSalePrice();
            if (precoPraticado == null || precoPraticado.signum() <= 0) {
                throw new BusinessValidationException("O produto possui preco de venda invalido");
            }
            BigDecimal valorTotalItem = validarValorPersistido(
                    itemRequisicao.quantidade().multiply(precoPraticado));
            venda.adicionarItem(ItemVenda.builder()
                    .itemId(item.getId())
                    .quantidade(itemRequisicao.quantidade())
                    .precoUnitarioTabela(precoPraticado)
                    .precoPraticado(precoPraticado)
                    .valorTotalItem(valorTotalItem)
                    .build());
            totalBruto = totalBruto.add(valorTotalItem);
        }

        BigDecimal descontos = requisicao.descontos() == null
                ? BigDecimal.ZERO
                : validarValorPersistido(requisicao.descontos());
        BigDecimal acrescimos = requisicao.acrescimos() == null
                ? BigDecimal.ZERO
                : validarValorPersistido(requisicao.acrescimos());
        BigDecimal valorLiquido = validarValorPersistido(totalBruto.subtract(descontos).add(acrescimos));
        if (valorLiquido.signum() <= 0) {
            throw new BusinessValidationException("O total liquido da venda deve ser maior que zero");
        }

        BigDecimal totalPagamentos = requisicao.pagamentos().stream()
                .map(PagamentoDTO::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        validarValorPersistido(totalPagamentos);
        if (totalPagamentos.compareTo(valorLiquido) < 0) {
            throw new BusinessValidationException(
                    "O valor dos pagamentos deve ser igual ou maior que o total liquido da venda");
        }

        venda.getPagamentos().clear();
        for (PagamentoDTO pagamentoRequisicao : requisicao.pagamentos()) {
            venda.adicionarPagamento(PagamentoVenda.builder()
                    .formaPagamento(pagamentoRequisicao.formaPagamento())
                    .valorPago(pagamentoRequisicao.valor())
                    .build());
        }
        venda.setClienteId(requisicao.clienteId());
        venda.setValorBruto(validarValorPersistido(totalBruto));
        venda.setDescontos(descontos);
        venda.setAcrescimos(acrescimos);
        venda.setValorLiquido(valorLiquido);
    }

    private BigDecimal validarValorPersistido(BigDecimal valor) {
        BigDecimal arredondado = valor.setScale(2, RoundingMode.HALF_UP);
        if (arredondado.precision() - arredondado.scale() > 13) {
            throw new BusinessValidationException("O valor excede a precisao suportada pela persistencia");
        }
        return arredondado;
    }
}
