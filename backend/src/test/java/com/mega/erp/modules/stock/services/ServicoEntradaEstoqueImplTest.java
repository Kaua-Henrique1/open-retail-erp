package com.mega.erp.modules.stock.services;

import com.mega.erp.infra.exception.ConflictException;
import com.mega.erp.modules.stock.adapters.AdaptadorLeituraXmlJackson;
import com.mega.erp.modules.stock.domain.EstoqueFilial;
import com.mega.erp.modules.stock.domain.StatusCorrespondenciaEntrada;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.domain.TipoMovimentacao;
import com.mega.erp.modules.stock.domain.MovimentacaoEstoque;
import com.mega.erp.modules.stock.domain.MotivoOperacao;
import com.mega.erp.modules.stock.dto.confirm.ItemConfirmacaoEntradaDTO;
import com.mega.erp.modules.stock.dto.confirm.RequisicaoConfirmacaoEntradaDTO;
import com.mega.erp.modules.stock.dto.preview.RespostaPreviaXmlDTO;
import com.mega.erp.modules.stock.exception.XmlInvalidoException;
import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.modules.stock.repository.RepositorioEstoqueFilial;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import com.mega.erp.modules.stock.repository.RepositorioMovimentacaoEstoque;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoEntradaEstoqueImplTest {

    private static final String VALID_XML = """
            <nfeProc>
              <NFe>
                <infNFe Id="NFe123">
                  <emit><CNPJ>12345678000195</CNPJ><xNome>Fornecedor</xNome></emit>
                  <det><prod><cEAN>7890000000001</cEAN><xProd>Produto cadastrado</xProd><qCom>2.5</qCom><vUnCom>4.25</vUnCom></prod></det>
                  <det><prod><cEAN>7890000000002</cEAN><xProd>Produto novo</xProd><qCom>3</qCom><vUnCom>7.50</vUnCom></prod></det>
                </infNFe>
              </NFe>
            </nfeProc>
            """;

    @Mock
    private RepositorioItem itemRepository;
    @Mock
    private RepositorioEstoqueFilial estoqueFilialRepository;
    @Mock
    private RepositorioMovimentacaoEstoque stockMovementRepository;

    private ServicoEntradaEstoqueImpl service;

    @BeforeEach
    void setUp() {
        service = new ServicoEntradaEstoqueImpl(
                new AdaptadorLeituraXmlJackson(),
                itemRepository,
                estoqueFilialRepository,
                stockMovementRepository);
    }

    @Test
    void preVisualizacaoLeQuantidadesESeparaItensEncontradosENaoCadastrados() {
        UUID itemId = UUID.randomUUID();
        Item existing = Item.builder()
                .id(itemId)
                .barcode("7890000000001")
                .name("Produto cadastrado no sistema")
                .build();
        when(itemRepository.findByBarcodeIn(List.of("7890000000001", "7890000000002")))
                .thenReturn(List.of(existing));

        RespostaPreviaXmlDTO preview = service.processXmlPreview(xmlFile(VALID_XML));

        assertEquals(2, preview.getItems().size());
        assertEquals(StatusCorrespondenciaEntrada.MATCHED, preview.getItems().get(0).getMatchStatus());
        assertEquals(itemId, preview.getItems().get(0).getSystemItemId());
        assertEquals(new BigDecimal("2.5"), preview.getItems().get(0).getXmlQuantity());
        assertEquals(StatusCorrespondenciaEntrada.NOT_FOUND, preview.getItems().get(1).getMatchStatus());
        assertEquals(new BigDecimal("3"), preview.getItems().get(1).getXmlQuantity());
        assertFalse(preview.isReadyForConfirmation());
    }

    @Test
    void preVisualizacaoRejeitaXmlVazioMalformadoOuSemItens() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.xml", "application/xml", new byte[0]);
        MockMultipartFile malformedFile = xmlFile("<nfeProc><NFe>");
        MockMultipartFile itemlessFile = xmlFile("<nfeProc><NFe><infNFe/></NFe></nfeProc>");

        assertThrows(XmlInvalidoException.class, () -> service.processXmlPreview(emptyFile));
        assertThrows(XmlInvalidoException.class, () -> service.processXmlPreview(malformedFile));
        assertThrows(XmlInvalidoException.class, () -> service.processXmlPreview(itemlessFile));
    }

    @Test
    void preVisualizacaoMarcaItemSemGtinComoCodigoAusente() {
        String xml = """
                <nfeProc><NFe><infNFe>
                  <det><prod><cEAN>SEM GTIN</cEAN><xProd>Produto sem GTIN</xProd><qCom>1</qCom><vUnCom>2.00</vUnCom></prod></det>
                </infNFe></NFe></nfeProc>
                """;

        RespostaPreviaXmlDTO preview = service.processXmlPreview(xmlFile(xml));

        assertEquals(StatusCorrespondenciaEntrada.BARCODE_MISSING, preview.getItems().get(0).getMatchStatus());
        assertFalse(preview.isReadyForConfirmation());
    }

    @Test
    void preVisualizacaoProntaQuandoTodosOsItensEstaoCadastrados() {
        String xml = """
                <nfeProc><NFe><infNFe>
                  <det><prod><cEAN>7890000000001</cEAN><xProd>Produto 1</xProd><qCom>1</qCom><vUnCom>2.00</vUnCom></prod></det>
                  <det><prod><cEAN>7890000000002</cEAN><xProd>Produto 2</xProd><qCom>2</qCom><vUnCom>3.00</vUnCom></prod></det>
                </infNFe></NFe></nfeProc>
                """;
        Item firstItem = Item.builder().id(UUID.randomUUID()).barcode("7890000000001").name("Produto 1").build();
        Item secondItem = Item.builder().id(UUID.randomUUID()).barcode("7890000000002").name("Produto 2").build();
        when(itemRepository.findByBarcodeIn(List.of("7890000000001", "7890000000002")))
                .thenReturn(List.of(firstItem, secondItem));

        RespostaPreviaXmlDTO preview = service.processXmlPreview(xmlFile(xml));

        assertTrue(preview.isReadyForConfirmation());
        assertEquals(StatusCorrespondenciaEntrada.MATCHED, preview.getItems().get(0).getMatchStatus());
        assertEquals(StatusCorrespondenciaEntrada.MATCHED, preview.getItems().get(1).getMatchStatus());
    }

    @Test
    void confirmacaoAtualizaEstoqueERegistraEntradaComUsuarioAutenticado() {
        UUID branchId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Item item = Item.builder()
                .id(itemId)
                .stockControlled(true)
                .batchControlled(false)
                .build();
        when(stockMovementRepository.existsByOriginDocumentAndReason("NF-123", MotivoOperacao.COMPRA))
                .thenReturn(false);
        when(itemRepository.findAllById(List.of(itemId))).thenReturn(List.of(item));
        when(estoqueFilialRepository.findByBranchIdAndItemId(branchId, itemId)).thenReturn(Optional.empty());

        service.confirmInbound(confirmRequest(branchId, itemId), userId);

        ArgumentCaptor<Iterable<EstoqueFilial>> stockCaptor = ArgumentCaptor.forClass(Iterable.class);
        verify(estoqueFilialRepository).saveAll(stockCaptor.capture());
        EstoqueFilial updatedStock = stockCaptor.getValue().iterator().next();
        assertEquals(new BigDecimal("5"), updatedStock.getCurrentBalance());

        ArgumentCaptor<Iterable<MovimentacaoEstoque>> movementCaptor = ArgumentCaptor.forClass(Iterable.class);
        verify(stockMovementRepository).saveAll(movementCaptor.capture());
        MovimentacaoEstoque movement = movementCaptor.getValue().iterator().next();
        assertEquals(TipoMovimentacao.ENTRADA, movement.getType());
        assertEquals(userId, movement.getUserId());
        assertEquals(BigDecimal.ZERO, movement.getPreviousBalance());
        assertEquals(new BigDecimal("5"), movement.getCurrentBalance());
    }

    @Test
    void confirmacaoRejeitaItemInexistenteComoEntidadeNaoProcessavel() {
        UUID itemId = UUID.randomUUID();
        when(stockMovementRepository.existsByOriginDocumentAndReason("NF-123", MotivoOperacao.COMPRA))
                .thenReturn(false);
        when(itemRepository.findAllById(List.of(itemId))).thenReturn(List.of());

        assertThrows(UnprocessableEntityException.class,
                () -> service.confirmInbound(confirmRequest(UUID.randomUUID(), itemId), UUID.randomUUID()));

        verify(estoqueFilialRepository, never()).saveAll(any());
        verify(stockMovementRepository, never()).saveAll(any());
    }

    @Test
    void confirmacaoSomaQuantidadeAoSaldoExistente() {
        UUID branchId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        Item item = stockControlledItem(itemId, false);
        EstoqueFilial existingStock = EstoqueFilial.builder()
                .branchId(branchId)
                .itemId(itemId)
                .currentBalance(new BigDecimal("10"))
                .build();
        when(stockMovementRepository.existsByOriginDocumentAndReason("NF-123", MotivoOperacao.COMPRA))
                .thenReturn(false);
        when(itemRepository.findAllById(List.of(itemId))).thenReturn(List.of(item));
        when(estoqueFilialRepository.findByBranchIdAndItemId(branchId, itemId))
                .thenReturn(Optional.of(existingStock));

        service.confirmInbound(confirmRequest(branchId, itemId), UUID.randomUUID());

        ArgumentCaptor<Iterable<EstoqueFilial>> stockCaptor = ArgumentCaptor.forClass(Iterable.class);
        verify(estoqueFilialRepository).saveAll(stockCaptor.capture());
        assertEquals(new BigDecimal("15"), stockCaptor.getValue().iterator().next().getCurrentBalance());

        ArgumentCaptor<Iterable<MovimentacaoEstoque>> movementCaptor = ArgumentCaptor.forClass(Iterable.class);
        verify(stockMovementRepository).saveAll(movementCaptor.capture());
        MovimentacaoEstoque movement = movementCaptor.getValue().iterator().next();
        assertEquals(new BigDecimal("10"), movement.getPreviousBalance());
        assertEquals(new BigDecimal("15"), movement.getCurrentBalance());
    }

    @Test
    void confirmacaoDuplicadaNaoPersisteEstoqueNemMovimentacao() {
        when(stockMovementRepository.existsByOriginDocumentAndReason("NF-123", MotivoOperacao.COMPRA))
                .thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.confirmInbound(confirmRequest(UUID.randomUUID(), UUID.randomUUID()), UUID.randomUUID()));

        verify(estoqueFilialRepository, never()).saveAll(any());
        verify(stockMovementRepository, never()).saveAll(any());
        verify(itemRepository, never()).findAllById(any());
    }

    @Test
    void confirmacaoRejeitaItemSemControleDeEstoqueSemPersistir() {
        UUID itemId = UUID.randomUUID();
        prepararConfirmacao(itemId, Item.builder()
                .id(itemId)
                .stockControlled(false)
                .batchControlled(false)
                .build());

        assertThrows(IllegalArgumentException.class,
                () -> service.confirmInbound(confirmRequest(UUID.randomUUID(), itemId), UUID.randomUUID()));

        verificarSemPersistencia();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"0", "-1"})
    void confirmacaoRejeitaQuantidadeMenorOuIgualAZero(String quantity) {
        UUID itemId = UUID.randomUUID();
        prepararConfirmacao(itemId, stockControlledItem(itemId, false));
        RequisicaoConfirmacaoEntradaDTO request = confirmRequest(UUID.randomUUID(), itemId);
        request.getItems().get(0).setQuantityConfirmed(new BigDecimal(quantity));

        assertThrows(IllegalArgumentException.class,
                () -> service.confirmInbound(request, UUID.randomUUID()));

        verificarSemPersistencia();
    }

    @Test
    void confirmacaoRejeitaItemControladoPorLoteSemLoteInformado() {
        UUID itemId = UUID.randomUUID();
        prepararConfirmacao(itemId, stockControlledItem(itemId, true));

        assertThrows(IllegalArgumentException.class,
                () -> service.confirmInbound(confirmRequest(UUID.randomUUID(), itemId), UUID.randomUUID()));

        verificarSemPersistencia();
    }

    private void prepararConfirmacao(UUID itemId, Item item) {
        when(stockMovementRepository.existsByOriginDocumentAndReason("NF-123", MotivoOperacao.COMPRA))
                .thenReturn(false);
        when(itemRepository.findAllById(List.of(itemId))).thenReturn(List.of(item));
    }

    private void verificarSemPersistencia() {
        verify(estoqueFilialRepository, never()).saveAll(any());
        verify(stockMovementRepository, never()).saveAll(any());
    }

    private static Item stockControlledItem(UUID itemId, boolean batchControlled) {
        return Item.builder()
                .id(itemId)
                .stockControlled(true)
                .batchControlled(batchControlled)
                .build();
    }

    private static RequisicaoConfirmacaoEntradaDTO confirmRequest(UUID branchId, UUID itemId) {
        return RequisicaoConfirmacaoEntradaDTO.builder()
                .branchId(branchId)
                .originDocument("NF-123")
                .items(List.of(ItemConfirmacaoEntradaDTO.builder()
                        .itemId(itemId)
                        .quantityConfirmed(new BigDecimal("5"))
                        .unitValue(new BigDecimal("2.50"))
                        .build()))
                .build();
    }

    private static MockMultipartFile xmlFile(String xml) {
        return new MockMultipartFile("file", "nfe.xml", "application/xml", xml.getBytes());
    }
}
