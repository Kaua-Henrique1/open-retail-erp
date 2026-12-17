package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BusinessValidationException;
import com.mega.erp.infra.exception.BadRequestException;
import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.TerminalCaixa;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.dto.RequisicaoAberturaTurnoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoFechamentoTurnoDTO;
import com.mega.erp.modules.sales.dto.RespostaTurnoCaixaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoAbrirTurnoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioMovimentacaoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioTerminalCaixa;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoAbrirTurnoCaixaImpl implements CasoDeUsoAbrirTurnoCaixa {

    private final RepositorioTerminalCaixa repositorioTerminalCaixa;
    private final RepositorioTurnoCaixa repositorioTurnoCaixa;
    private final RepositorioMovimentacaoCaixa repositorioMovimentacaoCaixa;

    @Override
    @Transactional
    public RespostaTurnoCaixaDTO abrir(RequisicaoAberturaTurnoDTO requisicao, UUID utilizadorId) {
        TerminalCaixa terminal = repositorioTerminalCaixa.buscarPorIdComBloqueio(requisicao.terminalId())
                .orElseThrow(() -> new EntityNotFoundException("Terminal de caixa nao encontrado"));

        if (!Boolean.TRUE.equals(terminal.getActive())) {
            throw new BusinessValidationException("Nao e possivel abrir turno em terminal inativo");
        }
        if (!repositorioTurnoCaixa.findByUserIdAndStatus(utilizadorId, StatusTurno.ABERTO).isEmpty()) {
            throw new ConflictException("O operador ja possui um turno aberto");
        }
        if (!repositorioTurnoCaixa.findByCashTerminal_IdAndStatus(
                terminal.getId(), StatusTurno.ABERTO).isEmpty()) {
            throw new ConflictException("O terminal ja possui um turno aberto");
        }

        TurnoCaixa turno;
        try {
            turno = repositorioTurnoCaixa.saveAndFlush(TurnoCaixa.builder()
                    .cashTerminal(terminal)
                    .userId(utilizadorId)
                    .openedAt(LocalDateTime.now())
                    .openingBalance(requisicao.saldoInicial())
                    .systemCalculatedBalance(requisicao.saldoInicial())
                    .status(StatusTurno.ABERTO)
                    .build());
        } catch (org.springframework.dao.DataIntegrityViolationException exception) {
            throw new ConflictException("Operador ou terminal ja possui turno aberto");
        }

        return new RespostaTurnoCaixaDTO(
                turno.getId(),
                terminal.getId(),
                turno.getUserId(),
                turno.getOpenedAt(),
                turno.getClosedAt(),
                turno.getOpeningBalance(),
                turno.getSystemCalculatedBalance(),
                turno.getOperatorDeclaredBalance(),
                turno.getStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RespostaTurnoCaixaDTO> listar(
            StatusTurno status,
            UUID terminalId,
            UUID operadorId,
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            int pagina,
            int tamanho,
            UUID utilizadorAutenticadoId,
            boolean administrador) {
        validarPeriodo(dataInicio, dataFim);
        UUID operadorFiltrado = administrador ? operadorId : utilizadorAutenticadoId;
        Pageable pageable = PageRequest.of(
                pagina,
                tamanho,
                Sort.by(Sort.Order.desc("openedAt"), Sort.Order.desc("id")));
        return repositorioTurnoCaixa.buscar(
                        status, terminalId, dataInicio, dataFim, operadorFiltrado, pageable)
                .map(this::mapear);
    }

    @Override
    @Transactional(readOnly = true)
    public RespostaTurnoCaixaDTO buscar(UUID turnoId, UUID utilizadorId, boolean administrador) {
        TurnoCaixa turno = repositorioTurnoCaixa.findById(turnoId)
                .orElseThrow(() -> new EntityNotFoundException("Turno de caixa nao encontrado"));
        verificarEscopo(turno, utilizadorId, administrador);
        return mapear(turno);
    }

    @Override
    @Transactional
    public RespostaTurnoCaixaDTO fechar(
            UUID turnoId,
            RequisicaoFechamentoTurnoDTO requisicao,
            UUID utilizadorId,
            boolean administrador) {
        TurnoCaixa turno = repositorioTurnoCaixa.buscarPorIdComBloqueio(turnoId)
                .orElseThrow(() -> new EntityNotFoundException("Turno de caixa nao encontrado"));
        verificarEscopo(turno, utilizadorId, administrador);
        if (turno.getStatus() != StatusTurno.ABERTO) {
            throw new ConflictException("O turno ja foi encerrado");
        }

        BigDecimal saldoCalculado = turno.getOpeningBalance() == null
                ? BigDecimal.ZERO
                : turno.getOpeningBalance();
        for (var movimentacao : repositorioMovimentacaoCaixa
                .findByCashShift_IdOrderByOccurredAtAscIdAsc(turnoId)) {
            saldoCalculado = saldoCalculado.add(
                    movimentacao.getMovementType().apply(movimentacao.getAmount()));
        }
        saldoCalculado = saldoCalculado.setScale(2, java.math.RoundingMode.HALF_UP);

        turno.setSystemCalculatedBalance(saldoCalculado);
        turno.setOperatorDeclaredBalance(requisicao.saldoDeclarado());
        turno.setClosedAt(LocalDateTime.now());
        turno.setStatus(saldoCalculado.compareTo(requisicao.saldoDeclarado()) == 0
                ? StatusTurno.FECHADO
                : StatusTurno.COM_QUEBRA);
        return mapear(repositorioTurnoCaixa.saveAndFlush(turno));
    }

    private void validarPeriodo(LocalDateTime dataInicio, LocalDateTime dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new BadRequestException("A data inicial deve ser anterior ou igual à data final");
        }
    }

    private void verificarEscopo(TurnoCaixa turno, UUID utilizadorId, boolean administrador) {
        if (!administrador && !turno.getUserId().equals(utilizadorId)) {
            throw new EntityNotFoundException("Turno de caixa nao encontrado");
        }
    }

    private RespostaTurnoCaixaDTO mapear(TurnoCaixa turno) {
        return new RespostaTurnoCaixaDTO(
                turno.getId(),
                turno.getCashTerminal().getId(),
                turno.getUserId(),
                turno.getOpenedAt(),
                turno.getClosedAt(),
                turno.getOpeningBalance(),
                turno.getSystemCalculatedBalance(),
                turno.getOperatorDeclaredBalance(),
                turno.getStatus());
    }
}
