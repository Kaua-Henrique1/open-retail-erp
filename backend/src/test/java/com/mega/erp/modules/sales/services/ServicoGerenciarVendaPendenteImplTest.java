package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.infra.exception.NotImplementedApiException;
import com.mega.erp.modules.sales.domain.FormaPagamento;
import com.mega.erp.modules.sales.domain.ItemVenda;
import com.mega.erp.modules.sales.domain.PagamentoVenda;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoStatusVendaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoGerenciarVendaPendenteImplTest {

    @Mock
    private RepositorioVenda repositorioVenda;

    @Mock
    private ServicoComporVenda servicoComporVenda;

    @InjectMocks
    private ServicoGerenciarVendaPendenteImpl service;

    @Test
    void editaVendaPendenteDoProprioTurno() {
        UUID operadorId = UUID.randomUUID();
        Venda venda = vendaPendente(operadorId, StatusTurno.ABERTO);
        RequisicaoVendaDTO requisicao = new RequisicaoVendaDTO(null, List.of(), List.of());
        when(repositorioVenda.buscarPorIdComBloqueio(venda.getId())).thenReturn(Optional.of(venda));
        when(repositorioVenda.saveAndFlush(venda)).thenReturn(venda);

        service.atualizar(venda.getId(), requisicao, operadorId, false);

        verify(servicoComporVenda).aplicar(requisicao, venda);
        verify(repositorioVenda).saveAndFlush(venda);
    }

    @Test
    void cancelaVendaPendenteComAuditoriaSemRemoverItensEPagamentos() {
        UUID operadorId = UUID.randomUUID();
        Venda venda = vendaPendente(operadorId, StatusTurno.ABERTO);
        venda.adicionarItem(ItemVenda.builder()
                .itemId(UUID.randomUUID())
                .quantidade(BigDecimal.ONE)
                .build());
        venda.adicionarPagamento(PagamentoVenda.builder()
                .formaPagamento(FormaPagamento.DINHEIRO)
                .valorPago(new BigDecimal("10.00"))
                .build());
        when(repositorioVenda.buscarPorIdComBloqueio(venda.getId())).thenReturn(Optional.of(venda));
        when(repositorioVenda.saveAndFlush(venda)).thenReturn(venda);

        var response = service.transicionar(
                venda.getId(),
                new RequisicaoAtualizacaoStatusVendaDTO(StatusVenda.CANCELADA, "Cliente desistiu"),
                operadorId,
                false);

        assertEquals(StatusVenda.CANCELADA, response.status());
        assertEquals(1, venda.getItens().size());
        assertEquals(1, venda.getPagamentos().size());
        assertEquals(operadorId, venda.getCanceladaPor());
        assertEquals("Cliente desistiu", venda.getMotivoCancelamento());
        org.junit.jupiter.api.Assertions.assertNotNull(venda.getCanceladaEm());
    }

    @Test
    void ocultaVendaDeOutroOperador() {
        Venda venda = vendaPendente(UUID.randomUUID(), StatusTurno.ABERTO);
        when(repositorioVenda.buscarPorIdComBloqueio(venda.getId())).thenReturn(Optional.of(venda));

        assertThrows(EntityNotFoundException.class,
                () -> service.atualizar(
                        venda.getId(),
                        new RequisicaoVendaDTO(null, List.of(), List.of()),
                        UUID.randomUUID(),
                        false));
        verify(servicoComporVenda, never()).aplicar(any(), any());
    }

    @Test
    void naoPermiteEditarVendaAposFechamentoOuConclusao() {
        UUID operadorId = UUID.randomUUID();
        Venda turnoFechado = vendaPendente(operadorId, StatusTurno.FECHADO);
        when(repositorioVenda.buscarPorIdComBloqueio(turnoFechado.getId()))
                .thenReturn(Optional.of(turnoFechado));
        assertThrows(ConflictException.class,
                () -> service.atualizar(
                        turnoFechado.getId(),
                        new RequisicaoVendaDTO(null, List.of(), List.of()),
                        operadorId,
                        false));

        Venda concluida = vendaPendente(operadorId, StatusTurno.ABERTO);
        concluida.setStatus(StatusVenda.CONCLUIDA);
        when(repositorioVenda.buscarPorIdComBloqueio(concluida.getId()))
                .thenReturn(Optional.of(concluida));
        assertThrows(ConflictException.class,
                () -> service.atualizar(
                        concluida.getId(),
                        new RequisicaoVendaDTO(null, List.of(), List.of()),
                        operadorId,
                        false));
    }

    @Test
    void conclusaoAguardaIntegracaoComEstoque() {
        UUID operadorId = UUID.randomUUID();
        Venda venda = vendaPendente(operadorId, StatusTurno.ABERTO);
        when(repositorioVenda.buscarPorIdComBloqueio(venda.getId())).thenReturn(Optional.of(venda));

        assertThrows(NotImplementedApiException.class,
                () -> service.transicionar(
                        venda.getId(),
                        new RequisicaoAtualizacaoStatusVendaDTO(StatusVenda.CONCLUIDA, null),
                        operadorId,
                        false));
        verify(repositorioVenda, never()).saveAndFlush(any(Venda.class));
    }

    private Venda vendaPendente(UUID operadorId, StatusTurno statusTurno) {
        return Venda.builder()
                .id(UUID.randomUUID())
                .turnoCaixa(TurnoCaixa.builder()
                        .id(UUID.randomUUID())
                        .userId(operadorId)
                        .status(statusTurno)
                        .build())
                .status(StatusVenda.PENDENTE)
                .valorBruto(new BigDecimal("10.00"))
                .descontos(BigDecimal.ZERO)
                .acrescimos(BigDecimal.ZERO)
                .valorLiquido(new BigDecimal("10.00"))
                .build();
    }
}
