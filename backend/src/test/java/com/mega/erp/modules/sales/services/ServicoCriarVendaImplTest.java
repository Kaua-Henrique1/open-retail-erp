package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BusinessValidationException;
import com.mega.erp.infra.exception.IdempotencyConflictException;
import com.mega.erp.modules.sales.domain.FormaPagamento;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.ItemVendaDTO;
import com.mega.erp.modules.sales.dto.PagamentoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.ports.output.PortaIdempotencia;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoCriarVendaImplTest {

    @Mock
    private PortaIdempotencia portaIdempotencia;

    @Mock
    private RepositorioVenda repositorioVenda;

    @Mock
    private RepositorioTurnoCaixa repositorioTurnoCaixa;

    @Mock
    private RepositorioItem repositorioItem;

    @InjectMocks
    private ServicoCriarVendaImpl service;

    @Test
    void rejeitaPagamentoInferiorAoTotalDosItens() {
        UUID itemId = UUID.randomUUID();
        UUID utilizadorId = UUID.randomUUID();
        Item item = new Item();
        item.setId(itemId);
        item.setDefaultSalePrice(new BigDecimal("10.00"));

        RequisicaoVendaDTO requisicao = new RequisicaoVendaDTO(
                null,
                List.of(new ItemVendaDTO(itemId, new BigDecimal("2"))),
                List.of(new PagamentoDTO(FormaPagamento.DINHEIRO, new BigDecimal("15.00"))));

        when(portaIdempotencia.existe(anyString())).thenReturn(false);
        when(repositorioItem.findAllById(any())).thenReturn(List.of(item));

        assertThrows(BusinessValidationException.class,
                () -> service.executar(requisicao, UUID.randomUUID().toString(), utilizadorId));
        verify(repositorioVenda, never()).save(any());
        verify(portaIdempotencia, never()).salvar(anyString());
        verify(repositorioTurnoCaixa, never()).findByUserIdAndStatus(any(), any());
    }

    @Test
    void criaVendaComPagamentoMistoEPermiteTroco() {
        UUID itemId = UUID.randomUUID();
        UUID utilizadorId = UUID.randomUUID();
        TurnoCaixa turnoCaixa = turnoAberto(utilizadorId);
        Item item = new Item();
        item.setId(itemId);
        item.setDefaultSalePrice(new BigDecimal("10.0000"));

        RequisicaoVendaDTO requisicao = new RequisicaoVendaDTO(
                null,
                List.of(new ItemVendaDTO(itemId, new BigDecimal("2"))),
                List.of(
                        new PagamentoDTO(FormaPagamento.DINHEIRO, new BigDecimal("10.00")),
                        new PagamentoDTO(FormaPagamento.CREDITO, new BigDecimal("15.00"))));

        when(portaIdempotencia.existe(anyString())).thenReturn(false);
        when(repositorioTurnoCaixa.findByUserIdAndStatus(utilizadorId, StatusTurno.ABERTO))
                .thenReturn(List.of(turnoCaixa));
        when(repositorioItem.findAllById(any())).thenReturn(List.of(item));
        when(repositorioVenda.save(any(Venda.class))).thenAnswer(invocation -> {
            Venda venda = invocation.getArgument(0);
            venda.setId(UUID.randomUUID());
            return venda;
        });

        var resposta = service.executar(requisicao, UUID.randomUUID().toString(), utilizadorId);

        assertEquals(0, new BigDecimal("20").compareTo(resposta.valorTotal()));
        assertEquals(2, resposta.pagamentos().size());
        ArgumentCaptor<Venda> vendaCaptor = ArgumentCaptor.forClass(Venda.class);
        verify(repositorioVenda, times(1)).save(vendaCaptor.capture());
        assertEquals(turnoCaixa, vendaCaptor.getValue().getTurnoCaixa());
        verify(portaIdempotencia).salvar(anyString());
    }

    @Test
    void rejeitaChaveIdempotenciaJaConsumida() {
        String chave = UUID.randomUUID().toString();
        when(portaIdempotencia.existe(chave)).thenReturn(true);

        assertThrows(IdempotencyConflictException.class,
                () -> service.executar(
                        new RequisicaoVendaDTO(null, List.of(), List.of()),
                        chave,
                        UUID.randomUUID()));
        verify(repositorioVenda, never()).save(any());
        verify(repositorioItem, never()).findAllById(any());
        verify(repositorioTurnoCaixa, never()).findByUserIdAndStatus(any(), any());
    }

    @Test
    void rejeitaVendaQuandoUtilizadorNaoPossuiTurnoAberto() {
        UUID utilizadorId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        Item item = new Item();
        item.setId(itemId);
        item.setDefaultSalePrice(new BigDecimal("10.00"));

        when(portaIdempotencia.existe(anyString())).thenReturn(false);
        when(repositorioItem.findAllById(any())).thenReturn(List.of(item));
        when(repositorioTurnoCaixa.findByUserIdAndStatus(utilizadorId, StatusTurno.ABERTO))
                .thenReturn(List.of());

        assertThrows(BusinessValidationException.class,
                () -> service.executar(
                        new RequisicaoVendaDTO(
                                null,
                                List.of(new ItemVendaDTO(itemId, BigDecimal.ONE)),
                                List.of(new PagamentoDTO(
                                        FormaPagamento.DINHEIRO,
                                        new BigDecimal("10.00")))),
                        UUID.randomUUID().toString(),
                        utilizadorId));
        verify(repositorioVenda, never()).save(any());
        verify(portaIdempotencia, never()).salvar(anyString());
    }

    private TurnoCaixa turnoAberto(UUID utilizadorId) {
        return TurnoCaixa.builder()
                .id(UUID.randomUUID())
                .userId(utilizadorId)
                .status(StatusTurno.ABERTO)
                .build();
    }
}
