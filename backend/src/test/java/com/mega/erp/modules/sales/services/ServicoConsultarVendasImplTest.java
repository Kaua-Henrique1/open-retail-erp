package com.mega.erp.modules.sales.services;

import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.domain.TurnoCaixa;
import com.mega.erp.modules.sales.domain.Venda;
import com.mega.erp.modules.sales.repository.RepositorioVenda;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoConsultarVendasImplTest {

    @Mock
    private RepositorioVenda repositorioVenda;

    @InjectMocks
    private ServicoConsultarVendasImpl service;

    @Test
    void retornaDetalheComItensPagamentosETotais() {
        UUID operadorId = UUID.randomUUID();
        UUID turnoId = UUID.randomUUID();
        Venda venda = Venda.builder()
                .id(UUID.randomUUID())
                .turnoCaixa(TurnoCaixa.builder().id(turnoId).userId(operadorId).build())
                .status(StatusVenda.PENDENTE)
                .valorBruto(new BigDecimal("20.00"))
                .descontos(BigDecimal.ZERO)
                .acrescimos(BigDecimal.ZERO)
                .valorLiquido(new BigDecimal("20.00"))
                .dataHoraVenda(LocalDateTime.now())
                .build();
        when(repositorioVenda.findById(venda.getId())).thenReturn(Optional.of(venda));

        var detalhe = service.buscarPorId(venda.getId(), operadorId, false);

        assertEquals(turnoId, detalhe.turnoId());
        assertEquals(StatusVenda.PENDENTE, detalhe.status());
        assertEquals(0, new BigDecimal("20.00").compareTo(detalhe.valorLiquido()));
        assertEquals(0, detalhe.itens().size());
        assertEquals(0, detalhe.pagamentos().size());
    }

    @Test
    void escondeVendaDeOutroOperador() {
        UUID operadorId = UUID.randomUUID();
        Venda venda = Venda.builder()
                .id(UUID.randomUUID())
                .turnoCaixa(TurnoCaixa.builder().userId(UUID.randomUUID()).build())
                .build();
        when(repositorioVenda.findById(venda.getId())).thenReturn(Optional.of(venda));

        assertThrows(EntityNotFoundException.class,
                () -> service.buscarPorId(venda.getId(), operadorId, false));
    }

    @Test
    void listaComPaginaVaziaEFiltraPorOperador() {
        UUID operadorId = UUID.randomUUID();
        when(repositorioVenda.buscarResumos(
                eq(false), isNull(),
                eq(false), isNull(),
                eq(false), isNull(),
                eq(false), isNull(),
                eq(true), eq(operadorId),
                any(PageRequest.class)))
                .thenReturn(Page.empty());

        Page<?> pagina = service.listar(
                null, null, null, null, 0, 20, operadorId, false);

        assertEquals(0, pagina.getTotalElements());
        verify(repositorioVenda).buscarResumos(
                eq(false), isNull(),
                eq(false), isNull(),
                eq(false), isNull(),
                eq(false), isNull(),
                eq(true), eq(operadorId),
                any(PageRequest.class));
    }
}
