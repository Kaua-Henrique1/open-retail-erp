package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BusinessValidationException;
import com.mega.erp.infra.exception.IdempotencyConflictException;
import com.mega.erp.modules.sales.domain.FormaPagamento;
import com.mega.erp.modules.sales.domain.ItemVenda;
import com.mega.erp.modules.sales.domain.PagamentoVenda;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.ItemVendaDTO;
import com.mega.erp.modules.sales.dto.PagamentoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.ports.output.PortaIdempotencia;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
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
    private ServicoComporVenda servicoComporVenda;

    @InjectMocks
    private ServicoCriarVendaImpl service;

    @Test
    void criaVendaPendenteNoTurnoDoOperador() {
        UUID operadorId = UUID.randomUUID();
        UUID produtoId = UUID.randomUUID();
        TurnoCaixa turno = TurnoCaixa.builder()
                .id(UUID.randomUUID())
                .userId(operadorId)
                .status(StatusTurno.ABERTO)
                .build();
        RequisicaoVendaDTO requisicao = new RequisicaoVendaDTO(
                null,
                List.of(new ItemVendaDTO(produtoId, BigDecimal.ONE)),
                List.of(new PagamentoDTO(FormaPagamento.DINHEIRO, new BigDecimal("10.00"))));
        when(portaIdempotencia.existe(anyString())).thenReturn(false);
        when(repositorioTurnoCaixa.buscarPorOperadorEStatusComBloqueio(operadorId, StatusTurno.ABERTO))
                .thenReturn(List.of(turno));
        doAnswer(invocation -> {
            Venda venda = invocation.getArgument(1);
            venda.setValorBruto(new BigDecimal("10.00"));
            venda.setValorLiquido(new BigDecimal("10.00"));
            venda.setDescontos(BigDecimal.ZERO);
            venda.setAcrescimos(BigDecimal.ZERO);
            venda.adicionarItem(ItemVenda.builder()
                    .itemId(produtoId)
                    .quantidade(BigDecimal.ONE)
                    .build());
            venda.adicionarPagamento(PagamentoVenda.builder()
                    .formaPagamento(FormaPagamento.DINHEIRO)
                    .valorPago(new BigDecimal("10.00"))
                    .build());
            return null;
        }).when(servicoComporVenda).aplicar(eq(requisicao), any(Venda.class));
        when(repositorioVenda.save(any(Venda.class))).thenAnswer(invocation -> {
            Venda venda = invocation.getArgument(0);
            venda.setId(UUID.randomUUID());
            return venda;
        });

        var response = service.executar(requisicao, UUID.randomUUID().toString(), operadorId);

        ArgumentCaptor<Venda> vendaCaptor = ArgumentCaptor.forClass(Venda.class);
        verify(repositorioVenda, times(1)).save(vendaCaptor.capture());
        assertEquals(StatusVenda.PENDENTE, vendaCaptor.getValue().getStatus());
        assertEquals(turno, vendaCaptor.getValue().getTurnoCaixa());
        assertEquals(0, new BigDecimal("10.00").compareTo(response.valorTotal()));
        assertEquals(1, response.itens().size());
        verify(portaIdempotencia).salvar(anyString());
    }

    @Test
    void rejeitaChaveIdempotenciaJaConsumidaAntesDeConsultarTurno() {
        String chave = UUID.randomUUID().toString();
        when(portaIdempotencia.existe(chave)).thenReturn(true);

        assertThrows(IdempotencyConflictException.class,
                () -> service.executar(new RequisicaoVendaDTO(null, List.of(), List.of()), chave, UUID.randomUUID()));
        verify(repositorioTurnoCaixa, never()).buscarPorOperadorEStatusComBloqueio(any(), any());
        verify(servicoComporVenda, never()).aplicar(any(), any());
    }

    @Test
    void exigeUmTurnoAbertoParaRegistrarVenda() {
        UUID operadorId = UUID.randomUUID();
        when(portaIdempotencia.existe(anyString())).thenReturn(false);
        when(repositorioTurnoCaixa.buscarPorOperadorEStatusComBloqueio(operadorId, StatusTurno.ABERTO))
                .thenReturn(List.of());

        assertThrows(BusinessValidationException.class,
                () -> service.executar(
                        new RequisicaoVendaDTO(null, List.of(), List.of()),
                        UUID.randomUUID().toString(),
                        operadorId));
        verify(repositorioVenda, never()).save(any());
        verify(portaIdempotencia, never()).salvar(anyString());
    }

    @Test
    void rejeitaTurnoEncerradoAposLeituraComBloqueio() {
        UUID operador = UUID.randomUUID();
        when(repositorioTurnoCaixa.buscarPorOperadorEStatusComBloqueio(operador, StatusTurno.ABERTO))
                .thenReturn(List.of(TurnoCaixa.builder().status(StatusTurno.FECHADO).build()));

        assertThrows(BusinessValidationException.class, () -> service.executar(
                new RequisicaoVendaDTO(null, List.of(), List.of()), "venda", operador));
        verify(repositorioVenda, never()).save(any());
    }
}
