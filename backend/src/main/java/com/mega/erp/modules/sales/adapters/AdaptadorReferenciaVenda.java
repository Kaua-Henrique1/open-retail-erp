package com.mega.erp.modules.sales.adapters;

import com.mega.erp.modules.sales.ports.output.PortaReferenciaVenda;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AdaptadorReferenciaVenda implements PortaReferenciaVenda {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean clienteExiste(UUID clienteId) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "select exists (select 1 from pessoa where id = ?)",
                Boolean.class,
                clienteId));
    }

    @Override
    public boolean filialExiste(UUID filialId) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "select exists (select 1 from filial where id = ?)",
                Boolean.class,
                filialId));
    }
}
