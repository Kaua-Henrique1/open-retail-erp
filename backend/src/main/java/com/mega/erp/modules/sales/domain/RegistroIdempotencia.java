package com.mega.erp.modules.sales.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "registro_idempotencia")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegistroIdempotencia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "chave_idempotencia", nullable = false, unique = true, length = 36)
    private String chaveIdempotencia;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao;
}
