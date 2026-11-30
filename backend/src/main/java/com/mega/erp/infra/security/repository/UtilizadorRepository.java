package com.mega.erp.infra.security.repository;

import com.mega.erp.infra.security.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UtilizadorRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailLoginIgnoreCase(String emailLogin);

    boolean existsByEmailLoginIgnoreCase(String emailLogin);
}
