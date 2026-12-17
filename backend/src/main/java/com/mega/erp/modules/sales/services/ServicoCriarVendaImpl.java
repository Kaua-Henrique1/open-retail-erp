package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BusinessValidationException;
import com.mega.erp.infra.exception.IdempotencyConflictException;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.ItemVendaDTO;
import com.mega.erp.modules.sales.dto.PagamentoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.dto.RespostaVendaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoCriarVenda;
import com.mega.erp.modules.sales.ports.output.PortaIdempotencia;
import com.mega.erp.modules.sales.repository.RepositorioTurnoCaixa;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoCriarVendaImpl implements CasoDeUsoCriarVenda {

    private final PortaIdempotencia portaIdempotencia;
    private final RepositorioVenda repositorioVenda;
    private final RepositorioTurnoCaixa repositorioTurnoCaixa;
    private final ServicoComporVenda servicoComporVenda;

    @Override
    @Transactional
    public RespostaVendaDTO executar(
            RequisicaoVendaDTO requisicao,
            String chaveIdempotencia,
            UUID utilizadorId) {
        if (portaIdempotencia.existe(chaveIdempotencia)) {
            throw new IdempotencyConflictException(
                    "A chave de idempotencia ja foi utilizada");
        }

        List<TurnoCaixa> turnosAbertos = repositorioTurnoCaixa.buscarPorOperadorEStatusComBloqueio(
                utilizadorId,
                StatusTurno.ABERTO);
        if (turnosAbertos.isEmpty()) {
            throw new BusinessValidationException(
                    "O utilizador autenticado nao possui um turno de caixa aberto");
        }
        if (turnosAbertos.size() > 1) {
            throw new BusinessValidationException(
                    "O utilizador autenticado possui mais de um turno de caixa aberto");
        }

        TurnoCaixa turno = turnosAbertos.get(0);
        if (turno.getStatus() != StatusTurno.ABERTO) {
            throw new BusinessValidationException("O turno de caixa já foi encerrado");
        }

        Venda venda = Venda.builder()
                .turnoCaixa(turno)
                .status(StatusVenda.PENDENTE)
                .dataHoraVenda(LocalDateTime.now())
                .build();
        servicoComporVenda.aplicar(requisicao, venda);
        Venda vendaSalva = repositorioVenda.save(venda);
        portaIdempotencia.salvar(chaveIdempotencia);

        return mapear(vendaSalva);
    }

    private RespostaVendaDTO mapear(Venda venda) {
        List<ItemVendaDTO> itens = venda.getItens().stream()
                .map(item -> new ItemVendaDTO(item.getItemId(), item.getQuantidade()))
                .toList();
        List<PagamentoDTO> pagamentos = venda.getPagamentos().stream()
                .map(pagamento -> new PagamentoDTO(
                        pagamento.getFormaPagamento(),
                        pagamento.getValorPago()))
                .toList();

        return new RespostaVendaDTO(
                venda.getId(),
                venda.getClienteId(),
                itens,
                pagamentos,
                venda.getValorLiquido(),
                venda.getStatus(),
                venda.getDataHoraVenda());
    }
}
