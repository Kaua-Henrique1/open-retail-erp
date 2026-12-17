package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.modules.sales.domain.MovimentacaoCaixa;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.TerminalCaixa;
import com.mega.erp.modules.sales.domain.TipoMovimentacaoCaixa;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.dto.RequisicaoMovimentacaoCaixaDTO;
import com.mega.erp.modules.sales.repository.RepositorioMovimentacaoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoMovimentacaoCaixaImplTest {

    @Mock
    private RepositorioTurnoCaixa repositorioTurnoCaixa;

    @Mock
    private RepositorioMovimentacaoCaixa repositorioMovimentacaoCaixa;

    @InjectMocks
    private ServicoMovimentacaoCaixaImpl service;

    @Test
    void registraSangriaNoTurnoDoOperador() {
        UUID operadorId = UUID.randomUUID();
        UUID turnoId = UUID.randomUUID();
        TurnoCaixa turno = turno(turnoId, operadorId, StatusTurno.ABERTO);
        when(repositorioTurnoCaixa.buscarPorIdComBloqueio(turnoId)).thenReturn(Optional.of(turno));
        when(repositorioMovimentacaoCaixa.totalMovimentado(turnoId)).thenReturn(BigDecimal.ZERO);
        when(repositorioMovimentacaoCaixa.save(any(MovimentacaoCaixa.class)))
                .thenAnswer(invocation -> {
                    MovimentacaoCaixa movimento = invocation.getArgument(0);
                    movimento.setId(UUID.randomUUID());
                    return movimento;
                });

        var response = service.registrar(
                turnoId,
                new RequisicaoMovimentacaoCaixaDTO(
                        TipoMovimentacaoCaixa.SANGRIA,
                        new BigDecimal("5.00"),
                        "Retirada para troco"),
                operadorId,
                false);

        assertEquals(turnoId, response.turnoId());
        assertEquals(operadorId, response.utilizadorId());
        assertEquals(TipoMovimentacaoCaixa.SANGRIA, response.tipo());
    }

    @Test
    void impedeMovimentacaoEmTurnoFechado() {
        UUID operadorId = UUID.randomUUID();
        UUID turnoId = UUID.randomUUID();
        when(repositorioTurnoCaixa.buscarPorIdComBloqueio(turnoId))
                .thenReturn(Optional.of(turno(turnoId, operadorId, StatusTurno.FECHADO)));

        assertThrows(ConflictException.class,
                () -> service.registrar(
                        turnoId,
                        new RequisicaoMovimentacaoCaixaDTO(
                                TipoMovimentacaoCaixa.SUPRIMENTO,
                                BigDecimal.ONE,
                                "Fundo"),
                        operadorId,
                        false));
        verify(repositorioMovimentacaoCaixa, never()).save(any());
    }

    @Test
    void ocultaTurnoDeOutroOperador() {
        UUID turnoId = UUID.randomUUID();
        when(repositorioTurnoCaixa.buscarPorIdComBloqueio(turnoId))
                .thenReturn(Optional.of(turno(turnoId, UUID.randomUUID(), StatusTurno.ABERTO)));

        assertThrows(EntityNotFoundException.class,
                () -> service.registrar(
                        turnoId,
                        new RequisicaoMovimentacaoCaixaDTO(
                                TipoMovimentacaoCaixa.SUPRIMENTO,
                                BigDecimal.ONE,
                                "Fundo"),
                        UUID.randomUUID(),
                        false));
    }

    @Test
    void rejeitaSuprimentoQuandoSaldoAcumuladoExcedeLimite() {
        UUID operador = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        var turno = turno(id, operador, StatusTurno.ABERTO);
        turno.setOpeningBalance(BigDecimal.ONE);
        when(repositorioTurnoCaixa.buscarPorIdComBloqueio(id)).thenReturn(Optional.of(turno));
        when(repositorioMovimentacaoCaixa.totalMovimentado(id)).thenReturn(new BigDecimal("9999999999998.99"));

        assertThrows(UnprocessableEntityException.class, () -> service.registrar(id,
                new RequisicaoMovimentacaoCaixaDTO(TipoMovimentacaoCaixa.SUPRIMENTO,
                        new BigDecimal("0.01"), "Fundo"), operador, false));
        verify(repositorioMovimentacaoCaixa, never()).save(any());
    }

    private TurnoCaixa turno(UUID id, UUID userId, StatusTurno status) {
        return TurnoCaixa.builder()
                .id(id)
                .cashTerminal(TerminalCaixa.builder().id(UUID.randomUUID()).build())
                .userId(userId)
                .status(status)
                .build();
    }
}
