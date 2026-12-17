package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RepositorioTurnoCaixa extends JpaRepository<TurnoCaixa, UUID> {

    List<TurnoCaixa> findByUserIdAndStatus(UUID userId, StatusTurno status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TurnoCaixa t where t.userId = :operadorId and t.status = :status")
    List<TurnoCaixa> buscarPorOperadorEStatusComBloqueio(
            @Param("operadorId") UUID operadorId, @Param("status") StatusTurno status);

    List<TurnoCaixa> findByCashTerminal_IdAndStatus(UUID terminalId, StatusTurno status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TurnoCaixa t join fetch t.cashTerminal where t.id = :id")
    Optional<TurnoCaixa> buscarPorIdComBloqueio(@Param("id") UUID id);

    @EntityGraph(attributePaths = "cashTerminal")
    @Query(
            value = """
                    select t from TurnoCaixa t
                    where (:filtrarStatus = false or t.status = :status)
                      and (:filtrarTerminalId = false or t.cashTerminal.id = :terminalId)
                      and (:filtrarDataInicio = false or t.openedAt >= :dataInicio)
                      and (:filtrarDataFim = false or t.openedAt <= :dataFim)
                      and (:filtrarOperadorId = false or t.userId = :operadorId)
                    """,
            countQuery = """
                    select count(t) from TurnoCaixa t
                    where (:filtrarStatus = false or t.status = :status)
                      and (:filtrarTerminalId = false or t.cashTerminal.id = :terminalId)
                      and (:filtrarDataInicio = false or t.openedAt >= :dataInicio)
                      and (:filtrarDataFim = false or t.openedAt <= :dataFim)
                      and (:filtrarOperadorId = false or t.userId = :operadorId)
                    """)
    Page<TurnoCaixa> buscar(
            @Param("filtrarStatus") boolean filtrarStatus,
            @Param("status") StatusTurno status,
            @Param("filtrarTerminalId") boolean filtrarTerminalId,
            @Param("terminalId") UUID terminalId,
            @Param("filtrarDataInicio") boolean filtrarDataInicio,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("filtrarDataFim") boolean filtrarDataFim,
            @Param("dataFim") LocalDateTime dataFim,
            @Param("filtrarOperadorId") boolean filtrarOperadorId,
            @Param("operadorId") UUID operadorId,
            Pageable pageable);
}
