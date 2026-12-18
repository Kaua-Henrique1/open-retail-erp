package com.mega.erp.modules.stock.services;

import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.modules.stock.exception.XmlInvalidoException;
import com.mega.erp.modules.stock.domain.StatusCorrespondenciaEntrada;
import com.mega.erp.modules.stock.domain.EstoqueFilial;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.domain.TipoMovimentacao;
import com.mega.erp.modules.stock.domain.MotivoOperacao;
import com.mega.erp.modules.stock.domain.MovimentacaoEstoque;
import com.mega.erp.modules.stock.dto.ProdutoNfeXmlDTO;
import com.mega.erp.modules.stock.dto.NfeXmlDTO;
import com.mega.erp.modules.stock.dto.confirm.RequisicaoConfirmacaoEntradaDTO;
import com.mega.erp.modules.stock.dto.confirm.RespostaConfirmacaoEntradaDTO;
import com.mega.erp.modules.stock.dto.preview.ItemPreviaXmlDTO;
import com.mega.erp.modules.stock.dto.preview.RespostaPreviaXmlDTO;
import com.mega.erp.modules.stock.ports.input.PortaLeituraXmlNfe;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoEntradaEstoque;
import com.mega.erp.modules.stock.repository.RepositorioEstoqueFilial;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import com.mega.erp.modules.stock.repository.RepositorioMovimentacaoEstoque;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ServicoEntradaEstoqueImpl implements CasoDeUsoEntradaEstoque {

    private final PortaLeituraXmlNfe xmlParserPort;
    private final RepositorioItem itemRepository;
    private final RepositorioEstoqueFilial estoqueFilialRepository;
    private final RepositorioMovimentacaoEstoque repository;

    @Override
    public RespostaPreviaXmlDTO processXmlPreview(MultipartFile xmlFile) {
        if (xmlFile == null || xmlFile.isEmpty()) {
            throw new XmlInvalidoException("O arquivo XML da NF-e é obrigatório e não pode estar vazio");
        }

        NfeXmlDTO nfeData = xmlParserPort.parseXml(xmlFile);

        List<String> barcodes = nfeData.getProdutos().stream()
                .map(ProdutoNfeXmlDTO::getBarcode)
                .filter(bc -> bc != null && !bc.trim().isEmpty() && !bc.equalsIgnoreCase("SEM GTIN"))
                .toList();

        Map<String, Item> existingItemsMap = itemRepository.findByBarcodeIn(barcodes).stream()
                .filter(item -> item.getBarcode() != null)
                .collect(Collectors.toMap(
                        Item::getBarcode,
                        item -> item,
                        (existing, replacement) -> existing));

        List<ItemPreviaXmlDTO> previewItems = nfeData.getProdutos().stream().map(prod -> {
            String barcode = prod.getBarcode();
            Item matchedItem = existingItemsMap.get(barcode);

            StatusCorrespondenciaEntrada status;
            UUID itemId = null;
            String systemName = null;

            if (barcode == null || barcode.trim().isEmpty() || barcode.equalsIgnoreCase("SEM GTIN")) {
                status = StatusCorrespondenciaEntrada.BARCODE_MISSING;
            } else if (matchedItem == null) {
                status = StatusCorrespondenciaEntrada.NOT_FOUND;
            } else {
                status = StatusCorrespondenciaEntrada.MATCHED;
                itemId = matchedItem.getId();
                systemName = matchedItem.getName();
            }

            // Usando o seu @Builder do ItemPreviaXmlDTO
            return ItemPreviaXmlDTO.builder()
                    .xmlProductName(prod.getName())
                    .systemProductName(systemName)
                    .barcode(barcode)
                    .xmlQuantity(prod.getQuantity())
                    .xmlUnitValue(prod.getUnitValue())
                    .matchStatus(status)
                    .systemItemId(itemId)
                    .build();
        }).toList();

        boolean isReady = previewItems.stream()
                .allMatch(item -> item.getMatchStatus() == StatusCorrespondenciaEntrada.MATCHED);

        return RespostaPreviaXmlDTO.builder()
                .originDocument(nfeData.getChaveAcesso())
                .supplierCnpj(nfeData.getCnpjEmitente())
                .supplierName(nfeData.getNomeEmitente())
                .readyForConfirmation(isReady)
                .items(previewItems)
                .build();
    }

    @Override
    @Transactional
    public RespostaConfirmacaoEntradaDTO confirmInbound(RequisicaoConfirmacaoEntradaDTO request, UUID userId) {
        if (repository.existsByOriginDocumentAndReason(request.getOriginDocument(), MotivoOperacao.COMPRA)) {
            throw new ConflictException(
                    "Já existe uma entrada de compra registrada para o documento " + request.getOriginDocument());
        }

        // TODO: Validar a existência da filial quando houver repositório/porta de filial disponível.
        List<UUID> itemIds = request.getItems().stream()
                .map(item -> {
                    if (item.getItemId() == null) {
                        throw new IllegalArgumentException("O ID do item é obrigatório");
                    }
                    return item.getItemId();
                })
                .distinct()
                .toList();
        Map<UUID, Item> itemsById = itemRepository.findAllById(itemIds).stream()
                .collect(Collectors.toMap(Item::getId, item -> item));

        List<UUID> missingItemIds = itemIds.stream()
                .filter(itemId -> !itemsById.containsKey(itemId))
                .toList();
        if (!missingItemIds.isEmpty()) {
            throw new UnprocessableEntityException("Itens não encontrados: " + missingItemIds);
        }

        request.getItems().forEach(inboundItem -> {
            Item item = itemsById.get(inboundItem.getItemId());
            if (!Boolean.TRUE.equals(item.getStockControlled())) {
                throw new IllegalArgumentException(
                        "O item " + inboundItem.getItemId() + " não controla estoque");
            }
            if (inboundItem.getQuantityConfirmed() == null
                    || inboundItem.getQuantityConfirmed().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "A quantidade confirmada do item " + inboundItem.getItemId() + " deve ser maior que zero");
            }
            if (Boolean.TRUE.equals(item.getBatchControlled()) && inboundItem.getBatchId() == null) {
                throw new IllegalArgumentException(
                        "O lote é obrigatório para o item " + inboundItem.getItemId());
            }
        });

        LocalDateTime timestamp = LocalDateTime.now(ZoneId.of("UTC"));
        Map<UUID, EstoqueFilial> stockByItemId = new HashMap<>();
        Map<UUID, BigDecimal> balancesByItemId = new HashMap<>();
        List<MovimentacaoEstoque> movements = new ArrayList<>();

        request.getItems().forEach(inboundItem -> {
            UUID itemId = inboundItem.getItemId();
            EstoqueFilial stock = stockByItemId.computeIfAbsent(itemId, id ->
                    estoqueFilialRepository.findByBranchIdAndItemId(request.getBranchId(), id)
                            .orElseGet(() -> EstoqueFilial.builder()
                                    .branchId(request.getBranchId())
                                    .itemId(id)
                                    .currentBalance(BigDecimal.ZERO)
                                    .build()));
            BigDecimal previousBalance = balancesByItemId.computeIfAbsent(itemId, id -> {
                BigDecimal balance = stock.getCurrentBalance();
                return balance != null ? balance : BigDecimal.ZERO;
            });

            MovimentacaoEstoque movement = MovimentacaoEstoque.builder()
                    .branchId(request.getBranchId())
                    .itemId(itemId)
                    .batchId(inboundItem.getBatchId())
                    .personId(request.getSupplierId())
                    .quantity(inboundItem.getQuantityConfirmed())
                    .unitValue(inboundItem.getUnitValue())
                    .apportionedTaxes(inboundItem.getApportionedTaxes() != null
                            ? inboundItem.getApportionedTaxes()
                            : BigDecimal.ZERO)
                    .type(TipoMovimentacao.ENTRADA)
                    .reason(MotivoOperacao.COMPRA)
                    .originDocument(request.getOriginDocument())
                    .userId(userId)
                    .dateTime(timestamp)
                    .build();
            movement.applyMovement(previousBalance, inboundItem.getQuantityConfirmed());

            stock.setCurrentBalance(movement.getCurrentBalance());
            balancesByItemId.put(itemId, movement.getCurrentBalance());
            movements.add(movement);
        });

        estoqueFilialRepository.saveAll(stockByItemId.values());
        repository.saveAll(movements);

        return RespostaConfirmacaoEntradaDTO.builder()
                .originDocument(request.getOriginDocument())
                .message("Entrada registrada com sucesso")
                .totalItemsProcessed(movements.size())
                .timestamp(timestamp)
                .build();
    }
}