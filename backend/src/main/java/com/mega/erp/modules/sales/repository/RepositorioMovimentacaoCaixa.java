package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.MovimentacaoCaixa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.UUID;

@Repository
public interface RepositorioMovimentacaoCaixa extends JpaRepository<MovimentacaoCaixa, UUID> {

    Page<MovimentacaoCaixa> findByCashShift_Id(UUID turnoId, Pageable pageable);

    @Query("""
            select coalesce(sum(case when m.movementType = SANGRIA then -m.amount else m.amount end), 0)
            from MovimentacaoCaixa m where m.cashShift.id = :turnoId
            """)
    BigDecimal totalMovimentado(@Param("turnoId") UUID turnoId);
}
