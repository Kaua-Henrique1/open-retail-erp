package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.EstoqueFilial;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class RepositorioEstoqueFilialTest {

    @Autowired
    private RepositorioEstoqueFilial estoqueFilialRepository;

    @Test
    void buscaSaldoSomenteQuandoFilialEItemCorrespondem() {
        UUID branchId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID otherBranchId = UUID.randomUUID();
        UUID otherItemId = UUID.randomUUID();
        EstoqueFilial stock = estoqueFilialRepository.save(EstoqueFilial.builder()
                .branchId(branchId)
                .itemId(itemId)
                .currentBalance(new BigDecimal("12.5"))
                .build());

        assertEquals(stock.getId(), estoqueFilialRepository
                .findByBranchIdAndItemId(branchId, itemId).orElseThrow().getId());
        assertTrue(estoqueFilialRepository.findByBranchIdAndItemId(otherBranchId, itemId).isEmpty());
        assertTrue(estoqueFilialRepository.findByBranchIdAndItemId(branchId, otherItemId).isEmpty());
    }
}
