package com.mega.erp.modules.stock.adapters;

import com.mega.erp.modules.stock.ports.output.PortaReferenciasCatalogo;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class AdaptadorReferenciasCatalogo implements PortaReferenciasCatalogo {

    private final JdbcClient jdbcClient;

    public AdaptadorReferenciasCatalogo(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public boolean empresaExiste(UUID id) {
        return jdbcClient.sql("select count(*) from empresa where id = :id")
                .param("id", id)
                .query(Long.class)
                .single() > 0;
    }

    @Override
    public Optional<UUID> buscarEmpresaDaCategoria(UUID categoriaId) {
        return jdbcClient.sql("select empresa_id from categoria where id = :id")
                .param("id", categoriaId)
                .query(UUID.class)
                .optional();
    }

    @Override
    public Optional<UUID> buscarEmpresaDaFilial(UUID filialId) {
        return jdbcClient.sql("select empresa_id from filial where id = :id")
                .param("id", filialId)
                .query(UUID.class)
                .optional();
    }
}
