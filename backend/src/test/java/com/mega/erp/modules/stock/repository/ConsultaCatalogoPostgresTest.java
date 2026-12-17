package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoConsultaItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "STK001_POSTGRES_URL", matches = "jdbc:postgresql:.*")
@SpringBootTest(properties = {
        "spring.config.import=",
        "api.security.token.secret=segredo-apenas-para-testes-de-catalogo",
        "spring.datasource.url=${STK001_POSTGRES_URL}",
        "spring.datasource.username=${STK001_POSTGRES_USER:postgres}",
        "spring.datasource.password=${STK001_POSTGRES_PASSWORD}",
        "spring.jpa.show-sql=false"
})
@Transactional
class ConsultaCatalogoPostgresTest {

    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private CasoDeUsoConsultaItem consulta;

    @Test
    void listaSemNomeComFiltrosOpcionaisNulosEExecutaContagem() {
        UUID empresaId = jdbc.sql("""
                insert into empresa (razao_social, cnpj)
                values ('Empresa consulta catálogo', '00000000000000') returning id
                """).query(UUID.class).single();
        for (String nome : new String[]{"Arroz", "Feijão"}) {
            jdbc.sql("""
                    insert into item (empresa_id, nome, tipo, preco_venda_padrao, controla_estoque)
                    values (:empresa, :nome, 'PRODUTO', 10, true)
                    """).param("empresa", empresaId).param("nome", nome).update();
        }

        var pagina = consulta.listarProdutos(null, null, null, null, null, null, PageRequest.of(0, 1));
        assertThat(pagina.getContent()).hasSize(1);
        assertThat(pagina.getTotalElements()).isGreaterThanOrEqualTo(2);
        assertThat(consulta.listarProdutos(null, null, null, TipoItem.PRODUTO, null, false,
                PageRequest.of(0, 1)).getContent()).hasSize(1);
        assertThat(consulta.listarProdutos("FEIJÃO", null, null, null, null, null,
                PageRequest.of(0, 20)).getContent()).anySatisfy(item -> assertThat(item.nome()).isEqualTo("Feijão"));
    }
}
