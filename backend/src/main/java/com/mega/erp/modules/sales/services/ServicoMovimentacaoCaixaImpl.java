package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.modules.sales.domain.MovimentacaoCaixa;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.dto.RequisicaoMovimentacaoCaixaDTO;
import com.mega.erp.modules.sales.dto.RespostaMovimentacaoCaixaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoMovimentacaoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioMovimentacaoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoMovimentacaoCaixaImpl implements CasoDeUsoMovimentacaoCaixa {

    private final RepositorioTurnoCaixa repositorioTurnoCaixa;
    private final RepositorioMovimentacaoCaixa repositorioMovimentacaoCaixa;

    @Override
    @Transactional
    public RespostaMovimentacaoCaixaDTO registrar(
            UUID turnoId,
            RequisicaoMovimentacaoCaixaDTO requisicao,
            UUID utilizadorId,
            boolean administrador) {
        TurnoCaixa turno = obterTurnoComBloqueio(turnoId);
        verificarEscopo(turno, utilizadorId, administrador);
        if (turno.getStatus() != StatusTurno.ABERTO) {
            throw new ConflictException("Nao e possivel movimentar turno encerrado");
        }

        var totalMovimentado = repositorioMovimentacaoCaixa.totalMovimentado(turnoId);
        turno.calcularSaldo(totalMovimentado.add(requisicao.tipo().apply(requisicao.valor())));

        MovimentacaoCaixa movimentacao = repositorioMovimentacaoCaixa.save(
                MovimentacaoCaixa.builder()
                        .cashShift(turno)
                        .authorizerUserId(utilizadorId)
                        .movementType(requisicao.tipo())
                        .amount(requisicao.valor())
                        .justification(requisicao.justificativa().trim())
                        .occurredAt(LocalDateTime.now())
                        .build());
        return mapear(movimentacao);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RespostaMovimentacaoCaixaDTO> listar(
            UUID turnoId,
            int pagina,
            int tamanho,
            UUID utilizadorId,
            boolean administrador) {
        TurnoCaixa turno = repositorioTurnoCaixa.findById(turnoId)
                .orElseThrow(() -> new EntityNotFoundException("Turno de caixa nao encontrado"));
        verificarEscopo(turno, utilizadorId, administrador);
        return repositorioMovimentacaoCaixa.findByCashShift_Id(
                        turnoId,
                        PageRequest.of(
                                pagina,
                                tamanho,
                                Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))))
                .map(this::mapear);
    }

    private TurnoCaixa obterTurnoComBloqueio(UUID turnoId) {
        return repositorioTurnoCaixa.buscarPorIdComBloqueio(turnoId)
                .orElseThrow(() -> new EntityNotFoundException("Turno de caixa nao encontrado"));
    }

    private void verificarEscopo(TurnoCaixa turno, UUID utilizadorId, boolean administrador) {
        if (!administrador && !turno.getUserId().equals(utilizadorId)) {
            throw new EntityNotFoundException("Turno de caixa nao encontrado");
        }
    }

    private RespostaMovimentacaoCaixaDTO mapear(MovimentacaoCaixa movimentacao) {
        return new RespostaMovimentacaoCaixaDTO(
                movimentacao.getId(),
                movimentacao.getCashShift().getId(),
                movimentacao.getAuthorizerUserId(),
                movimentacao.getMovementType(),
                movimentacao.getAmount(),
                movimentacao.getJustification(),
                movimentacao.getOccurredAt());
    }
}
