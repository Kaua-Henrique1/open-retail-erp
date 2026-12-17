package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.TerminalCaixa;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.dto.RequisicaoAtivoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoTerminalCaixaDTO;
import com.mega.erp.modules.sales.ports.output.PortaReferenciaVenda;
import com.mega.erp.modules.sales.repository.RepositorioTerminalCaixa;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class ServicoCriarTerminalCaixaImplTest {

    @Mock
    private RepositorioTerminalCaixa repositorioTerminalCaixa;

    @Mock
    private RepositorioTurnoCaixa repositorioTurnoCaixa;

    @Mock
    private PortaReferenciaVenda portaReferenciaVenda;

    @InjectMocks
    private ServicoCriarTerminalCaixaImpl service;

    @Test
    void criaTerminalAtivoSomenteParaFilialExistente() {
        UUID branchId = UUID.randomUUID();
        when(portaReferenciaVenda.filialExiste(branchId)).thenReturn(true);
        when(repositorioTerminalCaixa.save(any(TerminalCaixa.class)))
                .thenAnswer(invocation -> {
                    TerminalCaixa terminal = invocation.getArgument(0);
                    terminal.setId(UUID.randomUUID());
                    return terminal;
                });

        var response = service.criar(new RequisicaoTerminalCaixaDTO(branchId, "  PDV 1  ", null));

        assertEquals(branchId, response.filialId());
        assertEquals("PDV 1", response.nomeIdentificador());
        assertEquals(true, response.ativo());
    }

    @Test
    void naoInativaTerminalComTurnoAberto() {
        UUID terminalId = UUID.randomUUID();
        when(repositorioTerminalCaixa.buscarPorIdComBloqueio(terminalId))
                .thenReturn(Optional.of(TerminalCaixa.builder().id(terminalId).active(true).build()));
        when(repositorioTurnoCaixa.findByCashTerminal_IdAndStatus(terminalId, StatusTurno.ABERTO))
                .thenReturn(List.of(new TurnoCaixa()));

        assertThrows(ConflictException.class,
                () -> service.definirAtivo(terminalId, new RequisicaoAtivoTerminalCaixaDTO(false)));
        verify(repositorioTerminalCaixa, never()).save(any());
    }

    @Test
    void atualizaTerminalMantendoEstadoAtivo() {
        UUID terminalId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        TerminalCaixa terminal = TerminalCaixa.builder()
                .id(terminalId)
                .branchId(branchId)
                .identifierName("Antigo")
                .active(true)
                .build();
        when(repositorioTerminalCaixa.buscarPorIdComBloqueio(terminalId))
                .thenReturn(Optional.of(terminal));
        when(portaReferenciaVenda.filialExiste(branchId)).thenReturn(true);
        when(repositorioTerminalCaixa.save(terminal)).thenReturn(terminal);

        var response = service.atualizar(
                terminalId,
                new RequisicaoAtualizacaoTerminalCaixaDTO(branchId, "Novo", null));

        assertEquals("Novo", response.nomeIdentificador());
        assertEquals(true, response.ativo());
    }

    @Test
    void retornarErroQuandoFilialOuTerminalNaoExiste() {
        UUID terminalId = UUID.randomUUID();
        when(repositorioTerminalCaixa.findById(terminalId)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.buscar(terminalId));

        UUID branchId = UUID.randomUUID();
        when(portaReferenciaVenda.filialExiste(branchId)).thenReturn(false);
        assertThrows(EntityNotFoundException.class,
                () -> service.criar(new RequisicaoTerminalCaixaDTO(branchId, "PDV", null)));
        verify(repositorioTerminalCaixa, never()).save(any());
    }
}
