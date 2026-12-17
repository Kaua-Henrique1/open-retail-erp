package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.MovimentacaoCaixa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RepositorioMovimentacaoCaixa extends JpaRepository<MovimentacaoCaixa, UUID> {

    Page<MovimentacaoCaixa> findByCashShift_Id(UUID turnoId, Pageable pageable);

    List<MovimentacaoCaixa> findByCashShift_IdOrderByOccurredAtAscIdAsc(UUID turnoId);
}
