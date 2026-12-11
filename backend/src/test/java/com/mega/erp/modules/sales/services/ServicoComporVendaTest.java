package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BusinessValidationException;
import com.mega.erp.modules.sales.domain.FormaPagamento;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.ItemVendaDTO;
import com.mega.erp.modules.sales.dto.PagamentoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.ports.output.PortaReferenciaVenda;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoComporVendaTest {

    @Mock
    private PortaReferenciaVenda portaReferenciaVenda;

    @Mock
    private RepositorioItem repositorioItem;

    @InjectMocks
    private ServicoComporVenda service;

    @Test
    void calculaItensDescontosAcrescimosETotalLiquidoComPrecisaoPersistida() {
        UUID produtoId = UUID.randomUUID();
        Item produto = new Item();
        produto.setId(produtoId);
        produto.setDefaultSalePrice(new BigDecimal("10.1250"));
        when(repositorioItem.findAllById(List.of(produtoId))).thenReturn(List.of(produto));
        RequisicaoVendaDTO requisicao = new RequisicaoVendaDTO(
                null,
                List.of(new ItemVendaDTO(produtoId, new BigDecimal("1.5"))),
                List.of(new PagamentoDTO(FormaPagamento.DINHEIRO, new BigDecimal("15.00"))),
                new BigDecimal("1.00"),
                new BigDecimal("0.50"));
        Venda venda = new Venda();

        service.aplicar(requisicao, venda);

        assertEquals(0, new BigDecimal("15.19").compareTo(venda.getValorBruto()));
        assertEquals(0, new BigDecimal("1.00").compareTo(venda.getDescontos()));
        assertEquals(0, new BigDecimal("0.50").compareTo(venda.getAcrescimos()));
        assertEquals(0, new BigDecimal("14.69").compareTo(venda.getValorLiquido()));
        assertEquals(0, new BigDecimal("15.19")
                .compareTo(venda.getItens().get(0).getValorTotalItem()));
    }

    @Test
    void rejeitaProdutoSemPrecoValido() {
        UUID produtoId = UUID.randomUUID();
        Item produto = new Item();
        produto.setId(produtoId);
        produto.setDefaultSalePrice(BigDecimal.ZERO);
        when(repositorioItem.findAllById(List.of(produtoId))).thenReturn(List.of(produto));

        assertThrows(BusinessValidationException.class,
                () -> service.aplicar(requisicao(produtoId), new Venda()));
    }

    @Test
    void rejeitaClienteInexistenteEProdutoInexistente() {
        UUID clienteId = UUID.randomUUID();
        UUID produtoId = UUID.randomUUID();
        when(portaReferenciaVenda.clienteExiste(clienteId)).thenReturn(false);
        assertThrows(EntityNotFoundException.class,
                () -> service.aplicar(
                        new RequisicaoVendaDTO(
                                clienteId,
                                List.of(new ItemVendaDTO(produtoId, BigDecimal.ONE)),
                                List.of(new PagamentoDTO(
                                        FormaPagamento.DINHEIRO, new BigDecimal("10.00")))),
                        new Venda()));
        verify(repositorioItem, never()).findAllById(any());

        when(repositorioItem.findAllById(List.of(produtoId))).thenReturn(List.of());
        assertThrows(EntityNotFoundException.class,
                () -> service.aplicar(requisicao(produtoId), new Venda()));
    }

    @Test
    void rejeitaPagamentoInferiorAoTotalLiquido() {
        UUID produtoId = UUID.randomUUID();
        Item produto = new Item();
        produto.setId(produtoId);
        produto.setDefaultSalePrice(new BigDecimal("10.00"));
        when(repositorioItem.findAllById(List.of(produtoId))).thenReturn(List.of(produto));

        assertThrows(BusinessValidationException.class,
                () -> service.aplicar(
                        new RequisicaoVendaDTO(
                                null,
                                List.of(new ItemVendaDTO(produtoId, BigDecimal.ONE)),
                                List.of(new PagamentoDTO(
                                        FormaPagamento.DINHEIRO, new BigDecimal("9.00")))),
                        new Venda()));
    }

    private RequisicaoVendaDTO requisicao(UUID produtoId) {
        return new RequisicaoVendaDTO(
                null,
                List.of(new ItemVendaDTO(produtoId, BigDecimal.ONE)),
                List.of(new PagamentoDTO(FormaPagamento.DINHEIRO, new BigDecimal("10.00"))));
    }
}
