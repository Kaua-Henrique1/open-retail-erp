package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.TerminalCaixa;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RepositorioTerminalCaixa extends JpaRepository<TerminalCaixa, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TerminalCaixa t where t.id = :id")
    Optional<TerminalCaixa> buscarPorIdComBloqueio(@Param("id") UUID id);

    @Query(
            value = """
                    select t from TerminalCaixa t
                    where (:filialId is null or t.branchId = :filialId)
                      and (:ativo is null or t.active = :ativo)
                    """,
            countQuery = """
                    select count(t) from TerminalCaixa t
                    where (:filialId is null or t.branchId = :filialId)
                      and (:ativo is null or t.active = :ativo)
                    """)
    Page<TerminalCaixa> buscar(
            @Param("filialId") UUID filialId,
            @Param("ativo") Boolean ativo,
            Pageable pageable);
}
