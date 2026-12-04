package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.TipoMovimentacao;
import com.mega.erp.modules.stock.domain.MovimentacaoEstoque;
import com.mega.erp.modules.stock.domain.MotivoOperacao;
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
class RepositorioMovimentacaoEstoqueTest {

    @Autowired
    private RepositorioMovimentacaoEstoque stockMovementRepository;

    @Test
    void verificaExistenciaPorDocumentoDeOrigemEMotivo() {
        stockMovementRepository.save(movement("NF-123", MotivoOperacao.COMPRA, TipoMovimentacao.ENTRADA));

        assertTrue(stockMovementRepository.existsByOriginDocumentAndReason("NF-123", MotivoOperacao.COMPRA));
        assertFalse(stockMovementRepository.existsByOriginDocumentAndReason("NF-456", MotivoOperacao.COMPRA));
        assertFalse(stockMovementRepository.existsByOriginDocumentAndReason(
                "NF-123", MotivoOperacao.DEVOLUCAO_CLIENTE));
    }

    private static MovimentacaoEstoque movement(
            String originDocument,
            MotivoOperacao reason,
            TipoMovimentacao type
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
