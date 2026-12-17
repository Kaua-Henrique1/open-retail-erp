package com.mega.erp.infra.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    @Test
    void concorrenciaRetornaConflitoPadronizado() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/v1/sales/" + UUID.randomUUID());

        var resposta = new GlobalExceptionHandler().handleConcurrentModification(
                new ObjectOptimisticLockingFailureException("Venda", UUID.randomUUID()),
                request);

        assertEquals(409, resposta.getStatusCode().value());
        assertEquals(409, resposta.getBody().status());
        assertEquals("Conflict", resposta.getBody().error());
    }
}
