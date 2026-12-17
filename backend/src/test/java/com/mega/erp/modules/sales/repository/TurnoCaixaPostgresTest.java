package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.StatusTurno;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "STK001_POSTGRES_URL", matches = "jdbc:postgresql:.*")
@SpringBootTest(properties = {
        "spring.config.import=",
        "api.security.token.secret=segredo-apenas-para-testes-de-turno",
        "spring.datasource.url=${STK001_POSTGRES_URL}",
        "spring.datasource.username=${STK001_POSTGRES_USER:postgres}",
        "spring.datasource.password=${STK001_POSTGRES_PASSWORD}"
})
@Transactional
@Sql("/db/seed/V2__popular_dados_iniciais.sql")
class TurnoCaixaPostgresTest {

    @Autowired
    private RepositorioTurnoCaixa turnos;
    @Autowired
    private RepositorioMovimentacaoCaixa movimentos;
    @Autowired
    private JdbcClient jdbc;

    @Test
    void listaTurnosSemDatasComContagemEFiltraPorDataInicial() {
        var pagina = PageRequest.of(0, 1);
        assertThat(turnos.buscar(false, null, false, null, false, null, false, null,
                false, null, pagina).getTotalElements()).isPositive();
        assertThat(turnos.buscar(false, null, false, null, true, LocalDateTime.now().plusDays(1),
                false, null, false, null, pagina)).isEmpty();
    }

    @Test
    void bloqueiaTurnoESomaMovimentacoesComSinal() {
        var operador = UUID.fromString("00000000-0000-4000-8000-000000000303");
        var turno = turnos.buscarPorOperadorEStatusComBloqueio(operador, StatusTurno.ABERTO).get(0);
        var anterior = movimentos.totalMovimentado(turno.getId());
        jdbc.sql("""
                insert into movimentacao_caixa (turno_caixa_id, tipo_operacao, valor)
                values (:turno, 'SUPRIMENTO', 12.30), (:turno, 'SANGRIA', 2.10)
                """).param("turno", turno.getId()).update();
        assertThat(movimentos.totalMovimentado(turno.getId()).subtract(anterior))
                .isEqualByComparingTo("10.20");
    }
}
