package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RepositorioTurnoCaixa extends JpaRepository<TurnoCaixa, UUID> {

    List<TurnoCaixa> findByUserIdAndStatus(UUID userId, StatusTurno status);
}
