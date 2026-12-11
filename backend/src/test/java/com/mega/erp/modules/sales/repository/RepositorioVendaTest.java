package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.domain.TerminalCaixa;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.ResumoVendaDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class RepositorioVendaTest {

    @Autowired
    private RepositorioVenda repositorioVenda;

    @Autowired
    private RepositorioTerminalCaixa repositorioTerminalCaixa;

    @Autowired
    private RepositorioTurnoCaixa repositorioTurnoCaixa;

    @Test
    void buscaResumosPaginadosComEscopoDeOperadorEOrdenacaoEstavel() {
        UUID operadorId = UUID.randomUUID();
        TerminalCaixa terminal = repositorioTerminalCaixa.saveAndFlush(TerminalCaixa.builder()
                .branchId(UUID.randomUUID())
                .identifierName("PDV teste")
                .active(true)
                .build());
        TurnoCaixa turno = repositorioTurnoCaixa.saveAndFlush(TurnoCaixa.builder()
                .cashTerminal(terminal)
                .userId(operadorId)
                .openedAt(LocalDateTime.now().minusHours(1))
                .openingBalance(BigDecimal.ZERO)
                .status(StatusTurno.ABERTO)
                .build());

        Venda maisAntiga = salvarVenda(turno, LocalDateTime.now().minusMinutes(2), StatusVenda.PENDENTE);
        Venda maisRecente = salvarVenda(turno, LocalDateTime.now().minusMinutes(1), StatusVenda.PENDENTE);
        Venda cancelada = salvarVenda(turno, LocalDateTime.now().minusSeconds(90), StatusVenda.CANCELADA);
        TurnoCaixa turnoDeOutroOperador = repositorioTurnoCaixa.saveAndFlush(TurnoCaixa.builder()
                .cashTerminal(terminal)
                .userId(UUID.randomUUID())
                .openedAt(LocalDateTime.now().minusHours(1))
                .openingBalance(BigDecimal.ZERO)
                .status(StatusTurno.ABERTO)
                .build());
        salvarVenda(turnoDeOutroOperador, LocalDateTime.now(), StatusVenda.PENDENTE);

        Page<ResumoVendaDTO> pagina = repositorioVenda.buscarResumos(
                false,
                null,
                false,
                null,
                false,
                null,
                false,
                null,
                true,
                operadorId,
                PageRequest.of(0, 1, Sort.by(
                        Sort.Order.desc("dataHoraVenda"),
                        Sort.Order.desc("id"))));

        assertEquals(3, pagina.getTotalElements());
        assertEquals(1, pagina.getContent().size());
        assertEquals(maisRecente.getId(), pagina.getContent().get(0).id());

        Page<ResumoVendaDTO> paginaSeguinte = repositorioVenda.buscarResumos(
                false,
                null,
                false,
                null,
                false,
                null,
                false,
                null,
                true,
                operadorId,
                PageRequest.of(1, 1, Sort.by(
                        Sort.Order.desc("dataHoraVenda"),
                        Sort.Order.desc("id"))));
        assertEquals(cancelada.getId(), paginaSeguinte.getContent().get(0).id());
        assertEquals(maisAntiga.getId(), repositorioVenda.buscarResumos(
                false,
                null,
                false,
                null,
                false,
                null,
                false,
                null,
                true,
                operadorId,
                PageRequest.of(2, 1, Sort.by(
                        Sort.Order.desc("dataHoraVenda"),
                        Sort.Order.desc("id")))).getContent().get(0).id());
    }

    private Venda salvarVenda(TurnoCaixa turno, LocalDateTime dataHora, StatusVenda status) {
        return repositorioVenda.saveAndFlush(Venda.builder()
                .turnoCaixa(turno)
                .status(status)
                .valorBruto(new BigDecimal("10.00"))
                .descontos(BigDecimal.ZERO)
                .acrescimos(BigDecimal.ZERO)
                .valorLiquido(new BigDecimal("10.00"))
                .dataHoraVenda(dataHora)
                .build());
    }
}
