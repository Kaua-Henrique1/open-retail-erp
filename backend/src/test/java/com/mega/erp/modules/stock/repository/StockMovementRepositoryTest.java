package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.MovementType;
import com.mega.erp.modules.stock.domain.MovimentacaoEstoque;
import com.mega.erp.modules.stock.domain.OperationReason;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class StockMovementRepositoryTest {

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Test
    void verificaExistenciaPorDocumentoDeOrigemEMotivo() {
        stockMovementRepository.save(movement("NF-123", OperationReason.COMPRA, MovementType.ENTRADA));

        assertTrue(stockMovementRepository.existsByOriginDocumentAndReason("NF-123", OperationReason.COMPRA));
        assertFalse(stockMovementRepository.existsByOriginDocumentAndReason("NF-456", OperationReason.COMPRA));
        assertFalse(stockMovementRepository.existsByOriginDocumentAndReason(
                "NF-123", OperationReason.DEVOLUCAO_CLIENTE));
    }

    private static MovimentacaoEstoque movement(
            String originDocument,
            OperationReason reason,
            MovementType type
    ) {
        return MovimentacaoEstoque.builder()
                .branchId(UUID.randomUUID())
                .itemId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .type(type)
                .reason(reason)
                .originDocument(originDocument)
                .quantity(new BigDecimal("5"))
                .previousBalance(BigDecimal.ZERO)
                .currentBalance(new BigDecimal("5"))
                .unitValue(new BigDecimal("2.50"))
                .build();
    }
}
