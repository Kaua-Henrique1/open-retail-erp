package com.mega.erp.modules.sales.adapters;

import com.mega.erp.modules.sales.domain.RegistroIdempotencia;
import com.mega.erp.modules.sales.ports.output.PortaIdempotencia;
import com.mega.erp.modules.sales.repository.RepositorioRegistroIdempotencia;
import com.mega.erp.infra.exception.IdempotencyConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class AdaptadorIdempotencia implements PortaIdempotencia {

    private final RepositorioRegistroIdempotencia repositorio;

    public AdaptadorIdempotencia(RepositorioRegistroIdempotencia repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public boolean existe(String chave) {
        return repositorio.existsByChaveIdempotencia(chave);
    }

    @Override
    public void salvar(String chave) {
        try {
            repositorio.saveAndFlush(RegistroIdempotencia.builder()
                    .chaveIdempotencia(chave)
                    .dataCriacao(LocalDateTime.now())
                    .build());
        } catch (DataIntegrityViolationException exception) {
            throw new IdempotencyConflictException(
                    "A chave de idempotencia ja foi utilizada por outra requisicao");
        }
    }
}
