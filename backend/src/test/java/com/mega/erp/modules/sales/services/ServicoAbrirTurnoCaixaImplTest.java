package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BusinessValidationException;
import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.MovimentacaoCaixa;
import com.mega.erp.modules.sales.domain.TerminalCaixa;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.domain.TipoMovimentacaoCaixa;
import com.mega.erp.modules.sales.dto.RequisicaoAberturaTurnoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoFechamentoTurnoDTO;
import com.mega.erp.modules.sales.repository.RepositorioMovimentacaoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioTerminalCaixa;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoAbrirTurnoCaixaImplTest {

    @Mock
    private RepositorioTerminalCaixa repositorioTerminalCaixa;

    @Mock
    private RepositorioTurnoCaixa repositorioTurnoCaixa;

    @Mock
    private RepositorioMovimentacaoCaixa repositorioMovimentacaoCaixa;

    @InjectMocks
    private ServicoAbrirTurnoCaixaImpl service;

    @Test
    void abreTurnoEmTerminalAtivo() {
        UUID terminalId = UUID.randomUUID();
        UUID utilizadorId = UUID.randomUUID();
        TerminalCaixa terminal = TerminalCaixa.builder()
                .id(terminalId)
                .active(true)
                .build();
        when(repositorioTerminalCaixa.buscarPorIdComBloqueio(terminalId)).thenReturn(Optional.of(terminal));
        when(repositorioTurnoCaixa.findByUserIdAndStatus(utilizadorId, StatusTurno.ABERTO))
                .thenReturn(List.of());
        when(repositorioTurnoCaixa.findByCashTerminal_IdAndStatus(terminalId, StatusTurno.ABERTO))
                .thenReturn(List.of());
        when(repositorioTurnoCaixa.saveAndFlush(any(TurnoCaixa.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var resposta = service.abrir(
                new RequisicaoAberturaTurnoDTO(terminalId, new BigDecimal("25.00")),
                utilizadorId);

        assertEquals(terminalId, resposta.terminalId());
        assertEquals(StatusTurno.ABERTO, resposta.status());
        assertEquals(0, new BigDecimal("25.00").compareTo(resposta.saldoInicial()));
    }

    @Test
    void rejeitaTerminalInativo() {
        UUID terminalId = UUID.randomUUID();
        when(repositorioTerminalCaixa.buscarPorIdComBloqueio(terminalId))
                .thenReturn(Optional.of(TerminalCaixa.builder().id(terminalId).active(false).build()));

        assertThrows(BusinessValidationException.class,
                () -> service.abrir(
                        new RequisicaoAberturaTurnoDTO(terminalId, BigDecimal.ZERO),
                        UUID.randomUUID()));
        verify(repositorioTurnoCaixa, never()).save(any());
    }

    @Test
    void rejeitaOperadorQueJaTemTurnoAberto() {
        UUID terminalId = UUID.randomUUID();
        UUID utilizadorId = UUID.randomUUID();
        when(repositorioTerminalCaixa.buscarPorIdComBloqueio(terminalId))
                .thenReturn(Optional.of(TerminalCaixa.builder().id(terminalId).active(true).build()));
        when(repositorioTurnoCaixa.findByUserIdAndStatus(utilizadorId, StatusTurno.ABERTO))
                .thenReturn(List.of(new TurnoCaixa()));

        assertThrows(ConflictException.class,
                () -> service.abrir(
                        new RequisicaoAberturaTurnoDTO(terminalId, BigDecimal.ZERO),
                        utilizadorId));
        verify(repositorioTurnoCaixa, never()).save(any());
    }

    @Test
    void retorna404QuandoTerminalNaoExiste() {
        UUID terminalId = UUID.randomUUID();
        when(repositorioTerminalCaixa.buscarPorIdComBloqueio(terminalId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.abrir(
                        new RequisicaoAberturaTurnoDTO(terminalId, BigDecimal.ZERO),
                        UUID.randomUUID()));
    }

    @Test
    void fechaTurnoSomandoSangriasESuprimentosEDefineEstado() {
        UUID operadorId = UUID.randomUUID();
        UUID turnoId = UUID.randomUUID();
        TurnoCaixa turno = TurnoCaixa.builder()
                .id(turnoId)
                .cashTerminal(TerminalCaixa.builder().id(UUID.randomUUID()).build())
                .userId(operadorId)
                .openingBalance(new BigDecimal("20.00"))
                .status(StatusTurno.ABERTO)
                .build();
        when(repositorioTurnoCaixa.buscarPorIdComBloqueio(turnoId)).thenReturn(Optional.of(turno));
        when(repositorioMovimentacaoCaixa.findByCashShift_IdOrderByOccurredAtAscIdAsc(turnoId))
                .thenReturn(List.of(
                        MovimentacaoCaixa.builder()
                                .movementType(TipoMovimentacaoCaixa.SUPRIMENTO)
                                .amount(new BigDecimal("10.00"))
                                .build(),
                        MovimentacaoCaixa.builder()
                                .movementType(TipoMovimentacaoCaixa.SANGRIA)
                                .amount(new BigDecimal("5.00"))
                                .build()));
        when(repositorioTurnoCaixa.saveAndFlush(turno)).thenReturn(turno);

        var fechado = service.fechar(
                turnoId,
                new RequisicaoFechamentoTurnoDTO(new BigDecimal("25.00")),
                operadorId,
                false);

        assertEquals(StatusTurno.FECHADO, fechado.status());
        assertEquals(0, new BigDecimal("25.00").compareTo(fechado.saldoCalculadoSistema()));
        assertEquals(0, new BigDecimal("25.00").compareTo(fechado.saldoDeclaradoOperador()));
    }

    @Test
    void fechaComQuebraQuandoSaldoDeclaradoDiverge() {
        UUID operadorId = UUID.randomUUID();
        UUID turnoId = UUID.randomUUID();
        TurnoCaixa turno = TurnoCaixa.builder()
                .id(turnoId)
                .cashTerminal(TerminalCaixa.builder().id(UUID.randomUUID()).build())
                .userId(operadorId)
                .openingBalance(new BigDecimal("20.00"))
                .status(StatusTurno.ABERTO)
                .build();
        when(repositorioTurnoCaixa.buscarPorIdComBloqueio(turnoId)).thenReturn(Optional.of(turno));
        when(repositorioMovimentacaoCaixa.findByCashShift_IdOrderByOccurredAtAscIdAsc(turnoId))
                .thenReturn(List.of());
        when(repositorioTurnoCaixa.saveAndFlush(turno)).thenReturn(turno);

        var fechamento = service.fechar(
                turnoId,
                new RequisicaoFechamentoTurnoDTO(new BigDecimal("19.00")),
                operadorId,
                false);

        assertEquals(StatusTurno.COM_QUEBRA, fechamento.status());
    }
}
