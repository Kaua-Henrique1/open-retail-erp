package com.mega.erp.modules.sales.services;

import com.mega.erp.modules.sales.domain.TerminalCaixa;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.dto.RequisicaoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtivoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RespostaTerminalCaixaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoCriarTerminalCaixa;
import com.mega.erp.modules.sales.ports.output.PortaReferenciaVenda;
import com.mega.erp.modules.sales.repository.RepositorioTerminalCaixa;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import com.mega.erp.infra.exception.ConflictException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoCriarTerminalCaixaImpl implements CasoDeUsoCriarTerminalCaixa {

    private final RepositorioTerminalCaixa repositorioTerminalCaixa;
    private final RepositorioTurnoCaixa repositorioTurnoCaixa;
    private final PortaReferenciaVenda portaReferenciaVenda;

    @Override
    @Transactional
    public RespostaTerminalCaixaDTO criar(RequisicaoTerminalCaixaDTO requisicao) {
        if (!portaReferenciaVenda.filialExiste(requisicao.filialId())) {
            throw new EntityNotFoundException("Filial nao encontrada");
        }
        TerminalCaixa terminal = repositorioTerminalCaixa.save(TerminalCaixa.builder()
                .branchId(requisicao.filialId())
                .identifierName(requisicao.nomeIdentificador().trim())
                .macAddressUuid(requisicao.macAddressUuid())
                .active(true)
                .build());

        return mapear(terminal);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RespostaTerminalCaixaDTO> listar(UUID filialId, Boolean ativo, int pagina, int tamanho) {
        return repositorioTerminalCaixa.buscar(
                        filialId,
                        ativo,
                        PageRequest.of(pagina, tamanho, Sort.by(
                                Sort.Order.asc("identifierName"),
                                Sort.Order.asc("id"))))
                .map(this::mapear);
    }

    @Override
    @Transactional(readOnly = true)
    public RespostaTerminalCaixaDTO buscar(UUID terminalId) {
        return mapear(obterTerminal(terminalId));
    }

    @Override
    @Transactional
    public RespostaTerminalCaixaDTO atualizar(
            UUID terminalId,
            RequisicaoAtualizacaoTerminalCaixaDTO requisicao) {
        TerminalCaixa terminal = obterTerminalComBloqueio(terminalId);
        if (!portaReferenciaVenda.filialExiste(requisicao.filialId())) {
            throw new EntityNotFoundException("Filial nao encontrada");
        }
        if (!terminal.getBranchId().equals(requisicao.filialId())
                && possuiTurnoAberto(terminalId)) {
            throw new ConflictException("Nao e possivel transferir terminal com turno aberto");
        }

        terminal.setBranchId(requisicao.filialId());
        terminal.setIdentifierName(requisicao.nomeIdentificador().trim());
        terminal.setMacAddressUuid(requisicao.macAddressUuid());
        return mapear(repositorioTerminalCaixa.save(terminal));
    }

    @Override
    @Transactional
    public RespostaTerminalCaixaDTO definirAtivo(
            UUID terminalId,
            RequisicaoAtivoTerminalCaixaDTO requisicao) {
        TerminalCaixa terminal = obterTerminalComBloqueio(terminalId);
        if (Boolean.FALSE.equals(requisicao.ativo()) && possuiTurnoAberto(terminalId)) {
            throw new ConflictException("Nao e possivel inativar terminal com turno aberto");
        }
        terminal.setActive(requisicao.ativo());
        return mapear(repositorioTerminalCaixa.save(terminal));
    }

    private TerminalCaixa obterTerminal(UUID terminalId) {
        return repositorioTerminalCaixa.findById(terminalId)
                .orElseThrow(() -> new EntityNotFoundException("Terminal de caixa nao encontrado"));
    }

    private TerminalCaixa obterTerminalComBloqueio(UUID terminalId) {
        return repositorioTerminalCaixa.buscarPorIdComBloqueio(terminalId)
                .orElseThrow(() -> new EntityNotFoundException("Terminal de caixa nao encontrado"));
    }

    private boolean possuiTurnoAberto(UUID terminalId) {
        return !repositorioTurnoCaixa.findByCashTerminal_IdAndStatus(
                terminalId, StatusTurno.ABERTO).isEmpty();
    }

    private RespostaTerminalCaixaDTO mapear(TerminalCaixa terminal) {
        return new RespostaTerminalCaixaDTO(
                terminal.getId(),
                terminal.getBranchId(),
                terminal.getIdentifierName(),
                terminal.getMacAddressUuid(),
                Boolean.TRUE.equals(terminal.getActive()));
    }
}
