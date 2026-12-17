package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.dto.ResumoVendaDTO;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
public interface RepositorioVenda extends JpaRepository<Venda, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venda v join fetch v.turnoCaixa where v.id = :id")
    java.util.Optional<Venda> buscarPorIdComBloqueio(@Param("id") UUID id);

    @Query(
            value = """
                    select new com.mega.erp.modules.sales.dto.ResumoVendaDTO(
                        v.id, v.status, v.valorLiquido, v.dataHoraVenda, v.turnoCaixa.id
                    )
                    from Venda v
                    where (:filtrarStatus = false or v.status = :status)
                      and (:filtrarDataInicio = false or v.dataHoraVenda >= :dataInicio)
                      and (:filtrarDataFim = false or v.dataHoraVenda <= :dataFim)
                      and (:filtrarTurno = false or v.turnoCaixa.id = :turnoId)
                      and (:filtrarUtilizador = false or v.turnoCaixa.userId = :utilizadorId)
                    """,
            countQuery = """
                    select count(v)
                    from Venda v
                    where (:filtrarStatus = false or v.status = :status)
                      and (:filtrarDataInicio = false or v.dataHoraVenda >= :dataInicio)
                      and (:filtrarDataFim = false or v.dataHoraVenda <= :dataFim)
                      and (:filtrarTurno = false or v.turnoCaixa.id = :turnoId)
                      and (:filtrarUtilizador = false or v.turnoCaixa.userId = :utilizadorId)
                    """)
    Page<ResumoVendaDTO> buscarResumos(
            @Param("filtrarStatus") boolean filtrarStatus,
            @Param("status") StatusVenda status,
            @Param("filtrarDataInicio") boolean filtrarDataInicio,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("filtrarDataFim") boolean filtrarDataFim,
            @Param("dataFim") LocalDateTime dataFim,
            @Param("filtrarTurno") boolean filtrarTurno,
            @Param("turnoId") UUID turnoId,
            @Param("filtrarUtilizador") boolean filtrarUtilizador,
            @Param("utilizadorId") UUID utilizadorId,
            Pageable pageable);
}
