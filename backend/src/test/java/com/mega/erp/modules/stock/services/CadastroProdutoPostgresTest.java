package com.mega.erp.modules.stock.services;

import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.dto.RequisicaoProdutoDTO;
import com.mega.erp.modules.stock.exception.CodigoBarrasJaCadastradoException;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoCadastrarProduto;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoConsultaItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIfEnvironmentVariable(named = "STK001_POSTGRES_URL", matches = "jdbc:postgresql:.*")
@SpringBootTest(properties = {
        "spring.config.import=",
        "api.security.token.secret=segredo-apenas-para-testes-de-cadastro",
        "spring.datasource.url=${STK001_POSTGRES_URL}",
        "spring.datasource.username=${STK001_POSTGRES_USER:postgres}",
        "spring.datasource.password=${STK001_POSTGRES_PASSWORD}",
        "spring.jpa.show-sql=false"
})
class CadastroProdutoPostgresTest {

    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private CasoDeUsoCadastrarProduto cadastro;
    @Autowired
    private CasoDeUsoConsultaItem consulta;

    private UUID empresaId;
    private UUID filialId;
    private UUID categoriaId;
    private UUID utilizadorId;
    private String ean;

    @BeforeEach
    void prepararReferencias() {
        empresaId = jdbc.sql("insert into empresa (razao_social, cnpj) values ('Empresa STK-001', '00000000000000') returning id")
                .query(UUID.class).single();
        filialId = jdbc.sql("insert into filial (empresa_id, nome) values (:empresa, 'Filial STK-001') returning id")
                .param("empresa", empresaId).query(UUID.class).single();
        categoriaId = jdbc.sql("insert into categoria (empresa_id, nome) values (:empresa, 'Categoria STK-001') returning id")
                .param("empresa", empresaId).query(UUID.class).single();
        utilizadorId = jdbc.sql("""
                insert into utilizador (email_login, senha_hash, perfil_acesso)
                values (:email, 'hash de teste', 'STOCKIST') returning id
                """).param("email", UUID.randomUUID() + "@example.test").query(UUID.class).single();
        ean = Long.toString(ThreadLocalRandom.current().nextLong(1_000_000_000_000L, 10_000_000_000_000L));
    }

    @Test
    void persisteProdutoSaldoEMovimentoConsultaveis() {
        UUID itemId = cadastro.executar(requisicao(ean), utilizadorId).id();

        assertThat(consulta.getProductByEan(ean).id()).isEqualTo(itemId);
        assertThat(consulta.buscarProdutoPorId(itemId, filialId).saldoAtual()).isEqualByComparingTo("2.5000");
        var pagina = consulta.listarProdutos("ARROZ", ean, null, null, null, true, PageRequest.of(0, 1));
        assertThat(pagina.getTotalElements()).isEqualTo(1);
        assertThat(pagina.getContent()).singleElement().satisfies(produto -> {
            assertThat(produto.id()).isEqualTo(itemId);
            assertThat(produto.categoriaId()).isEqualTo(categoriaId);
            assertThat(produto.saldoAtual()).isEqualByComparingTo("2.5000");
        });
        assertThat(jdbc.sql("select categoria_id from item where id = :id")
                .param("id", itemId).query(UUID.class).single()).isEqualTo(categoriaId);
        assertThat(jdbc.sql("select saldo_atual from estoque_filial where item_id = :id and filial_id = :filial")
                .param("id", itemId).param("filial", filialId)
                .query(BigDecimal.class).single()).isEqualByComparingTo("2.5000");
        assertThat(jdbc.sql("""
                select quantidade from movimentacao_estoque
                where item_id = :id and filial_id = :filial and utilizador_id = :utilizador
                  and motivo_operacao = 'AJUSTE_INVENTARIO_ENTRADA' and saldo_anterior = 0
                """).param("id", itemId).param("filial", filialId).param("utilizador", utilizadorId)
                .query(BigDecimal.class).single()).isEqualByComparingTo("2.5000");
    }

    @Test
    void traduzRestricaoGlobalDeEanEPermiteItensSemEan() {
        UUID itemId = cadastro.executar(requisicao(ean), utilizadorId).id();
        UUID outraEmpresa = jdbc.sql("insert into empresa (razao_social, cnpj) values ('Outra empresa', '00000000000001') returning id")
                .query(UUID.class).single();

        assertThatThrownBy(() -> cadastro.executar(
                new RequisicaoProdutoDTO(outraEmpresa, TipoItem.PRODUTO, "Outro arroz", ean,
                        BigDecimal.TEN, null, null, null, null, null), utilizadorId))
                .isInstanceOf(CodigoBarrasJaCadastradoException.class);
        assertThat(consulta.getProductByEan(ean).id()).isEqualTo(itemId);
        assertThat(cadastro.executar(requisicao(null), utilizadorId).id())
                .isNotEqualTo(cadastro.executar(requisicao(null), utilizadorId).id());
    }

    @Test
    void desfazItemESaldoQuandoInsercaoDeMovimentoFalha() {
        assertThatThrownBy(() -> cadastro.executar(requisicao(ean), UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(jdbc.sql("select count(*) from item where codigo_barras = :ean")
                .param("ean", ean).query(Long.class).single()).isZero();
        assertThat(jdbc.sql("select count(*) from estoque_filial where filial_id = :filial")
                .param("filial", filialId).query(Long.class).single()).isZero();
        assertThat(jdbc.sql("select count(*) from movimentacao_estoque where filial_id = :filial")
                .param("filial", filialId).query(Long.class).single()).isZero();
    }

    private RequisicaoProdutoDTO requisicao(String codigoBarras) {
        return new RequisicaoProdutoDTO(empresaId, TipoItem.PRODUTO, "Arroz", codigoBarras, new BigDecimal("29.90"),
                new BigDecimal("2.5000"), BigDecimal.ONE, categoriaId, filialId, null);
    }
}
