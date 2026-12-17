package com.mega.erp.modules.sales.services;

import com.mega.erp.infra.exception.BadRequestException;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.dto.DetalheVendaDTO;
import com.mega.erp.modules.sales.dto.ItemVendaDTO;
import com.mega.erp.modules.sales.dto.PagamentoDTO;
import com.mega.erp.modules.sales.dto.ResumoVendaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoConsultarVendas;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoConsultarVendasImpl implements CasoDeUsoConsultarVendas {

    private final RepositorioVenda repositorioVenda;

    @Override
    @Transactional(readOnly = true)
    public DetalheVendaDTO buscarPorId(UUID vendaId, UUID utilizadorId, boolean administrador) {
        Venda venda = repositorioVenda.findById(vendaId)
                .orElseThrow(() -> new EntityNotFoundException("Venda nao encontrada"));

        if (!administrador && !venda.getTurnoCaixa().getUserId().equals(utilizadorId)) {
            throw new EntityNotFoundException("Venda nao encontrada");
        }

        return new DetalheVendaDTO(
                venda.getId(),
                venda.getClienteId(),
                venda.getTurnoCaixa().getId(),
                venda.getStatus(),
                venda.getValorBruto(),
                venda.getDescontos(),
                venda.getAcrescimos(),
                venda.getValorLiquido(),
                venda.getDataHoraVenda(),
                venda.getItens().stream()
                        .map(item -> new ItemVendaDTO(item.getItemId(), item.getQuantidade()))
                        .toList(),
                venda.getPagamentos().stream()
                        .map(pagamento -> new PagamentoDTO(
                                pagamento.getFormaPagamento(),
                                pagamento.getValorPago()))
                        .toList(),
                venda.getStatusFiscal(),
                venda.getChaveNfce(),
                venda.getProtocoloAutorizacao(),
                venda.getReciboLote());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ResumoVendaDTO> listar(
            StatusVenda status,
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            UUID turnoId,
            int pagina,
            int tamanho,
            UUID utilizadorId,
            boolean administrador) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new BadRequestException("A data inicial deve ser anterior ou igual à data final");
        }

        UUID operadorFiltrado = administrador ? null : utilizadorId;
        Pageable pageable = PageRequest.of(
                pagina,
                tamanho,
                Sort.by(Sort.Order.desc("dataHoraVenda"), Sort.Order.desc("id")));
        return repositorioVenda.buscarResumos(
                status != null,
                status,
                dataInicio != null,
                dataInicio,
                dataFim != null,
                dataFim,
                turnoId != null,
                turnoId,
                !administrador,
                operadorFiltrado,
                pageable);
    }
}
