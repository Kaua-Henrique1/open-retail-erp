package com.mega.erp.modules.sales.repository;

import com.mega.erp.modules.sales.domain.RegistroIdempotencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RepositorioRegistroIdempotencia extends JpaRepository<RegistroIdempotencia, UUID> {

    boolean existsByChaveIdempotencia(String chaveIdempotencia);
}
