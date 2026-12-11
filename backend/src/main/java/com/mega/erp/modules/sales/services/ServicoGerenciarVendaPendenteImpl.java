package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BadRequestException;
import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.infra.exception.NotImplementedApiException;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.ItemVendaDTO;
import com.mega.erp.modules.sales.dto.PagamentoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoStatusVendaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.dto.RespostaVendaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoGerenciarVendaPendente;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoGerenciarVendaPendenteImpl implements CasoDeUsoGerenciarVendaPendente {

    private final RepositorioVenda repositorioVenda;
    private final ServicoComporVenda servicoComporVenda;

    @Override
    @Transactional
    public RespostaVendaDTO atualizar(
            UUID vendaId,
            RequisicaoVendaDTO requisicao,
            UUID utilizadorId,
            boolean administrador) {
        Venda venda = obterVendaComBloqueio(vendaId);
        verificarEscopo(venda, utilizadorId, administrador);
        if (venda.getStatus() != StatusVenda.PENDENTE) {
            throw new ConflictException("Somente vendas PENDENTE podem ser editadas");
        }
        if (venda.getTurnoCaixa().getStatus() != StatusTurno.ABERTO) {
            throw new ConflictException("A venda nao pode ser editada apos o fechamento do turno");
        }

        servicoComporVenda.aplicar(requisicao, venda);
        return mapear(repositorioVenda.saveAndFlush(venda));
    }

    @Override
    @Transactional
    public RespostaVendaDTO transicionar(
            UUID vendaId,
            RequisicaoAtualizacaoStatusVendaDTO requisicao,
            UUID utilizadorId,
            boolean administrador) {
        Venda venda = obterVendaComBloqueio(vendaId);
        verificarEscopo(venda, utilizadorId, administrador);

        if (requisicao.status() == StatusVenda.CONCLUIDA) {
            throw new NotImplementedApiException(
                    "A conclusao depende da integracao atomica com o modulo de estoque");
        }
        if (requisicao.status() != StatusVenda.CANCELADA) {
            throw new ConflictException("Transicao para PENDENTE nao e permitida");
        }
        if (venda.getStatus() != StatusVenda.PENDENTE) {
            throw new ConflictException("Somente vendas PENDENTE podem ser canceladas sem compensar efeitos");
        }
        if (requisicao.motivo() == null || requisicao.motivo().isBlank()) {
            throw new BadRequestException("O motivo do cancelamento e obrigatorio");
        }

        venda.setStatus(StatusVenda.CANCELADA);
        venda.setCanceladaEm(LocalDateTime.now());
        venda.setCanceladaPor(utilizadorId);
        venda.setMotivoCancelamento(requisicao.motivo().trim());
        return mapear(repositorioVenda.saveAndFlush(venda));
    }

    private Venda obterVendaComBloqueio(UUID vendaId) {
        return repositorioVenda.buscarPorIdComBloqueio(vendaId)
                .orElseThrow(() -> new EntityNotFoundException("Venda nao encontrada"));
    }

    private void verificarEscopo(Venda venda, UUID utilizadorId, boolean administrador) {
        if (!administrador && !venda.getTurnoCaixa().getUserId().equals(utilizadorId)) {
            throw new EntityNotFoundException("Venda nao encontrada");
        }
    }

    private RespostaVendaDTO mapear(Venda venda) {
        return new RespostaVendaDTO(
                venda.getId(),
                venda.getClienteId(),
                venda.getItens().stream()
                        .map(item -> new ItemVendaDTO(item.getItemId(), item.getQuantidade()))
                        .toList(),
                venda.getPagamentos().stream()
                        .map(pagamento -> new PagamentoDTO(
                                pagamento.getFormaPagamento(), pagamento.getValorPago()))
                        .toList(),
                venda.getValorLiquido(),
                venda.getStatus(),
                venda.getDataHoraVenda());
    }
}
