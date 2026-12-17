package com.mega.erp.modules.stock.services;

import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.domain.MotivoOperacao;
import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.domain.TipoMovimentacao;
import com.mega.erp.modules.stock.dto.RequisicaoProdutoDTO;
import com.mega.erp.modules.stock.ports.output.PortaReferenciasCatalogo;
import com.mega.erp.modules.stock.repository.RepositorioEstoqueFilial;
import com.mega.erp.modules.stock.repository.RepositorioItem;
import com.mega.erp.modules.stock.repository.RepositorioMovimentacaoEstoque;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoCadastrarProdutoImplTest {

    private static final UUID EMPRESA_ID = UUID.randomUUID();
    private static final UUID FILIAL_ID = UUID.randomUUID();
    private static final UUID CATEGORIA_ID = UUID.randomUUID();
    private static final UUID UTILIZADOR_ID = UUID.randomUUID();
    private static final UUID ITEM_ID = UUID.randomUUID();

    @Mock
    private PortaReferenciasCatalogo referencias;
    @Mock
    private RepositorioItem itens;
    @Mock
    private RepositorioEstoqueFilial estoque;
    @Mock
    private RepositorioMovimentacaoEstoque movimentos;
    @InjectMocks
    private ServicoCadastrarProdutoImpl servico;

    @BeforeEach
    void configurarEmpresa() {
        when(referencias.empresaExiste(EMPRESA_ID)).thenReturn(true);
    }

    @Test
    void cadastraItemSemEscreverSaldoQuandoQuantidadeOmitida() {
        simularCadastro();
        assertThat(servico.executar(requisicao(null, null, null, null), UTILIZADOR_ID).id()).isEqualTo(ITEM_ID);
        verifyNoInteractions(estoque, movimentos);
    }

    @Test
    void registraSaldoInicialFracionarioComOperadorEReferencia() {
        BigDecimal quantidade = new BigDecimal("2.5000");
        when(referencias.buscarEmpresaDaCategoria(CATEGORIA_ID)).thenReturn(Optional.of(EMPRESA_ID));
        when(referencias.buscarEmpresaDaFilial(FILIAL_ID)).thenReturn(Optional.of(EMPRESA_ID));
        simularCadastro();

        servico.executar(requisicao(quantidade, FILIAL_ID, CATEGORIA_ID, null), UTILIZADOR_ID);

        verify(estoque).save(org.mockito.ArgumentMatchers.assertArg(saldo -> {
            assertThat(saldo.getItemId()).isEqualTo(ITEM_ID);
            assertThat(saldo.getBranchId()).isEqualTo(FILIAL_ID);
            assertThat(saldo.getCurrentBalance()).isEqualByComparingTo(quantidade);
        }));
        verify(movimentos).save(org.mockito.ArgumentMatchers.assertArg(movimento -> {
            assertThat(movimento.getItemId()).isEqualTo(ITEM_ID);
            assertThat(movimento.getUserId()).isEqualTo(UTILIZADOR_ID);
            assertThat(movimento.getBranchId()).isEqualTo(FILIAL_ID);
            assertThat(movimento.getType()).isEqualTo(TipoMovimentacao.ENTRADA);
            assertThat(movimento.getReason()).isEqualTo(MotivoOperacao.AJUSTE_INVENTARIO_ENTRADA);
            assertThat(movimento.getPreviousBalance()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(movimento.getCurrentBalance()).isEqualByComparingTo(quantidade);
        }));
    }

    @Test
    void exigeFilialParaSaldoInicial() {
        verificarRejeicao(requisicao(BigDecimal.ONE, null, null, null), UnprocessableEntityException.class);
    }

    @Test
    void exigeControleDeEstoqueParaSaldoInicial() {
        when(referencias.buscarEmpresaDaFilial(FILIAL_ID)).thenReturn(Optional.of(EMPRESA_ID));
        verificarRejeicao(requisicao(BigDecimal.ONE, FILIAL_ID, null, false), UnprocessableEntityException.class);
    }

    @Test
    void rejeitaFilialAusente() {
        when(referencias.buscarEmpresaDaFilial(FILIAL_ID)).thenReturn(Optional.empty());
        verificarRejeicao(requisicao(BigDecimal.ONE, FILIAL_ID, null, null), EntityNotFoundException.class);
    }

    @Test
    void rejeitaFilialDeOutraEmpresa() {
        when(referencias.buscarEmpresaDaFilial(FILIAL_ID)).thenReturn(Optional.of(UUID.randomUUID()));
        verificarRejeicao(requisicao(BigDecimal.ONE, FILIAL_ID, null, null), UnprocessableEntityException.class);
    }

    @Test
    void rejeitaCategoriaDeOutraEmpresa() {
        when(referencias.buscarEmpresaDaCategoria(CATEGORIA_ID)).thenReturn(Optional.of(UUID.randomUUID()));
        verificarRejeicao(requisicao(null, null, CATEGORIA_ID, null), UnprocessableEntityException.class);
    }

    private void verificarRejeicao(RequisicaoProdutoDTO requisicao, Class<? extends RuntimeException> erro) {
        assertThatThrownBy(() -> servico.executar(requisicao, UTILIZADOR_ID)).isInstanceOf(erro);
        verifyNoInteractions(itens, estoque, movimentos);
    }

    private void simularCadastro() {
        when(itens.saveAndFlush(any(Item.class))).thenAnswer(invocacao -> {
            Item item = invocacao.getArgument(0);
            item.setId(ITEM_ID);
            return item;
        });
    }

    private static RequisicaoProdutoDTO requisicao(BigDecimal quantidade, UUID filial, UUID categoria, Boolean controla) {
        return new RequisicaoProdutoDTO(EMPRESA_ID, TipoItem.PRODUTO, "Arroz", "7891234567890",
                new BigDecimal("29.90"), quantidade, null, categoria, filial, controla);
    }
}
