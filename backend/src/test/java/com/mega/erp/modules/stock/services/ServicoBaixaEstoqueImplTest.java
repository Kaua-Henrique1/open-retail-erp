package com.mega.erp.modules.stock.services;

import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.modules.stock.domain.EstoqueFilial;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.domain.MotivoBaixa;
import com.mega.erp.modules.stock.domain.MotivoOperacao;
import com.mega.erp.modules.stock.domain.MovimentacaoEstoque;
import com.mega.erp.modules.stock.domain.TipoMovimentacao;
import com.mega.erp.modules.stock.dto.writeoff.RequisicaoBaixaEstoqueDTO;
import com.mega.erp.modules.stock.dto.writeoff.RespostaBaixaEstoqueDTO;
import com.mega.erp.modules.stock.repository.RepositorioEstoqueFilial;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import com.mega.erp.modules.stock.repository.RepositorioMovimentacaoEstoque;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoBaixaEstoqueImplTest {

    @Mock
    private RepositorioItem itemRepository;
    @Mock
    private RepositorioEstoqueFilial estoqueFilialRepository;
    @Mock
    private RepositorioMovimentacaoEstoque movimentacaoEstoqueRepository;

    private ServicoBaixaEstoqueImpl service;

    @BeforeEach
    void setUp() {
        service = new ServicoBaixaEstoqueImpl(
                itemRepository,
                estoqueFilialRepository,
                movimentacaoEstoqueRepository);
    }

    @Test
    void baixaComSucessoDecrementaSaldoERegistraAuditoria() {
        UUID itemId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Item item = Item.builder()
                .id(itemId)
                .stockControlled(true)
                .defaultSalePrice(new BigDecimal("10.00"))
                .build();
        EstoqueFilial estoque = EstoqueFilial.builder()
                .branchId(branchId)
                .itemId(itemId)
                .currentBalance(new BigDecimal("15"))
                .build();
        RequisicaoBaixaEstoqueDTO request = new RequisicaoBaixaEstoqueDTO(
                itemId, 5, MotivoBaixa.AVARIADO, branchId);

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(estoqueFilialRepository.findByBranchIdAndItemId(branchId, itemId))
                .thenReturn(Optional.of(estoque));
        when(movimentacaoEstoqueRepository.save(any(MovimentacaoEstoque.class)))
                .thenAnswer(invocation -> {
                    MovimentacaoEstoque movement = invocation.getArgument(0);
                    movement.setId(UUID.randomUUID());
                    return movement;
                });

        RespostaBaixaEstoqueDTO response = service.execute(request, userId);

        assertEquals(new BigDecimal("10"), response.newBalance());
        assertEquals(new BigDecimal("15"), response.previousBalance());
        assertEquals(userId, response.userId());
        verify(estoqueFilialRepository).save(estoque);

        ArgumentCaptor<MovimentacaoEstoque> captor =
                ArgumentCaptor.forClass(MovimentacaoEstoque.class);
        verify(movimentacaoEstoqueRepository).save(captor.capture());
        MovimentacaoEstoque movement = captor.getValue();
        assertEquals(TipoMovimentacao.SAIDA, movement.getType());
        assertEquals(MotivoOperacao.PERDA_AVARIA, movement.getReason());
        assertEquals(MotivoBaixa.AVARIADO, movement.getMotivoBaixa());
        assertEquals(userId, movement.getUserId());
        assertEquals(new BigDecimal("5"), movement.getQuantity());
        assertEquals(new BigDecimal("10"), movement.getCurrentBalance());
    }

    @Test
    void baixaRetorna404QuandoProdutoNaoExiste() {
        UUID itemId = UUID.randomUUID();
        RequisicaoBaixaEstoqueDTO request = new RequisicaoBaixaEstoqueDTO(
                itemId, 1, MotivoBaixa.PERDA, UUID.randomUUID());
        when(itemRepository.findById(itemId)).thenReturn(Optional.empty());

        EntityNotFoundException exception =
                assertThrows(EntityNotFoundException.class, () -> service.execute(request, UUID.randomUUID()));

        assertEquals("Produto não encontrado", exception.getMessage());
    }

    @Test
    void baixaRetorna422QuandoSaldoInsuficiente() {
        UUID itemId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Item item = Item.builder().id(itemId).stockControlled(true).build();
        EstoqueFilial estoque = EstoqueFilial.builder()
                .branchId(branchId)
                .itemId(itemId)
                .currentBalance(new BigDecimal("3"))
                .build();
        RequisicaoBaixaEstoqueDTO request = new RequisicaoBaixaEstoqueDTO(
                itemId, 4, MotivoBaixa.PERDA, branchId);

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(estoqueFilialRepository.findByBranchIdAndItemId(branchId, itemId))
                .thenReturn(Optional.of(estoque));

        UnprocessableEntityException exception =
                assertThrows(UnprocessableEntityException.class, () -> service.execute(request, userId));

        assertEquals(
                "Saldo insuficiente. Quantidade solicitada: 4; saldo atual: 3",
                exception.getMessage());
    }
}
