package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.EstoqueFilial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface EstoqueFilialRepository extends JpaRepository<EstoqueFilial, UUID> {

    Optional<EstoqueFilial> findByBranchIdAndItemId(UUID branchId, UUID itemId);
}
