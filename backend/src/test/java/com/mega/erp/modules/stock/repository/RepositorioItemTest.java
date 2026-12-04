package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.Item;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class RepositorioItemTest {

    @Autowired
    private RepositorioItem itemRepository;
    @Autowired
    private RepositorioConsultaItem itemQueryRepository;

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
