package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.Categoria;
import com.mega.erp.modules.stock.domain.EstoqueFilial;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.dto.RespostaProdutoComSaldoDTO;
import com.mega.erp.modules.stock.services.ServicoConsultaItemImpl;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(ServicoConsultaItemImpl.class)
class RepositorioItemTest {

    @Autowired
    private RepositorioItem itemRepository;
    @Autowired
    private RepositorioConsultaItem itemQueryRepository;
    @Autowired
    private RepositorioEstoqueFilial estoque;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ServicoConsultaItemImpl consulta;

    @Test
    void buscaItemPorCodigoDeBarrasExistenteOuInexistente() {
        Item item = itemRepository.save(item("7890000000001", "Produto cadastrado"));

        assertTrue(itemQueryRepository.findByBarcode("7890000000001").isPresent());
        assertEquals(item.getId(), itemQueryRepository.findByBarcode("7890000000001").orElseThrow().getId());
        assertTrue(itemQueryRepository.findByBarcode("0000000000000").isEmpty());
    }

    @Test
    void buscaSomenteItensComCodigoDeBarrasPresenteNaLista() {
        Item firstItem = itemRepository.save(item("7890000000001", "Produto 1"));
        Item secondItem = itemRepository.save(item("7890000000002", "Produto 2"));

        List<Item> result = itemRepository.findByBarcodeIn(
                List.of("7890000000001", "inexistente", "7890000000002"));

        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(item -> item.getId().equals(firstItem.getId())));
        assertTrue(result.stream().anyMatch(item -> item.getId().equals(secondItem.getId())));
    }

    @Test
    void consultaCatalogoPaginadoComFiltrosECategoria() {
        Categoria categoria = Categoria.builder().companyId(UUID.randomUUID()).name("Mercearia").build();
        entityManager.persist(categoria);
        Item arroz = item("7890000000001", "Arroz 100% integral");
        arroz.setCompanyId(categoria.getCompanyId());
        arroz.setCategoryId(categoria.getId());
        itemRepository.save(arroz);
        itemRepository.save(item("7890000000002", "Aveia"));
        Item servico = item(null, "Entrega");
        servico.setType("SERVICO");
        itemRepository.save(servico);
        UUID filialId = UUID.randomUUID();
        gravarSaldo(arroz, filialId, "2.5000");

        var primeiraPagina = consulta.listarProdutos(null, null, null, null, null, null, PageRequest.of(0, 1));
        assertThat(primeiraPagina.getTotalElements()).isEqualTo(3);
        assertThat(primeiraPagina.getContent()).extracting(RespostaProdutoComSaldoDTO::nome)
                .containsExactly("Arroz 100% integral");

        var filtrados = consulta.listarProdutos("100% INTEGRAL", arroz.getBarcode(), categoria.getId(),
                TipoItem.PRODUTO, filialId, true, PageRequest.of(0, 1));
        assertThat(filtrados.getTotalElements()).isEqualTo(1);
        assertThat(filtrados.getContent()).singleElement().satisfies(resposta -> {
            assertThat(resposta.categoriaNome()).isEqualTo("Mercearia");
            assertThat(resposta.saldoAtual()).isEqualByComparingTo("2.5000");
        });
        assertThat(consulta.listarProdutos("Arroz_", null, null, null, null, false, PageRequest.of(0, 20)))
                .isEmpty();
        assertThat(consulta.listarProdutos(null, null, null, TipoItem.SERVICO, filialId, false, PageRequest.of(0, 20)))
                .singleElement().extracting(RespostaProdutoComSaldoDTO::id).isEqualTo(servico.getId());
    }

    @Test
    void usaSaldoDaFilialOuSaldoConsolidadoAntesDeFiltrar() {
        Item arroz = itemRepository.save(item("7890000000001", "Arroz"));
        UUID filialA = UUID.randomUUID();
        UUID filialB = UUID.randomUUID();
        gravarSaldo(arroz, filialA, "2.5000");
        gravarSaldo(arroz, filialB, "-3.0000");

        assertThat(consulta.buscarProdutoPorId(arroz.getId(), filialA).saldoAtual()).isEqualByComparingTo("2.5000");
        assertThat(consulta.buscarProdutoPorId(arroz.getId(), null).saldoAtual()).isEqualByComparingTo("-0.5000");
        assertThat(consulta.buscarProdutoPorId(arroz.getId(), UUID.randomUUID()).saldoAtual()).isZero();
        assertThat(consulta.listarProdutos(null, null, null, null, filialA, true, PageRequest.of(0, 20)))
                .singleElement().extracting(RespostaProdutoComSaldoDTO::id).isEqualTo(arroz.getId());
        assertThat(consulta.listarProdutos(null, null, null, null, null, true, PageRequest.of(0, 20))).isEmpty();
        assertThatThrownBy(() -> consulta.buscarProdutoPorId(UUID.randomUUID(), null))
                .isInstanceOf(EntityNotFoundException.class).hasMessage("Produto não encontrado");
    }

    private void gravarSaldo(Item item, UUID filialId, String saldo) {
        estoque.save(EstoqueFilial.builder().itemId(item.getId()).branchId(filialId)
                .currentBalance(new BigDecimal(saldo)).build());
    }

    private static Item item(String barcode, String name) {
        return Item.builder()
                .companyId(UUID.randomUUID())
                .type("PRODUTO")
                .barcode(barcode)
                .name(name)
                .defaultSalePrice(new BigDecimal("10.00"))
                .stockControlled(true)
                .batchControlled(false)
                .build();
    }
}
