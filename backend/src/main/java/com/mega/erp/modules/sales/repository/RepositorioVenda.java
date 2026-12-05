package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.Venda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RepositorioVenda extends JpaRepository<Venda, UUID> {
}
