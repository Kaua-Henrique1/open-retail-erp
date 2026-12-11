package com.mega.erp.modules.sales.controller;

import com.mega.erp.infra.exception.GlobalExceptionHandler;
import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.infra.security.config.SecurityConfig;
import com.mega.erp.infra.security.config.SecurityFilter;
import com.mega.erp.infra.security.config.TokenConfig;
import com.mega.erp.infra.security.handler.RestAccessDeniedHandler;
import com.mega.erp.infra.security.handler.RestAuthenticationEntryPoint;
import com.mega.erp.infra.security.handler.SecurityErrorWriter;
import com.mega.erp.infra.security.service.UserPrincipalService;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoMovimentacaoCaixa;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoTerminalCaixa;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoTurnoCaixa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        TerminalCaixaController.class,
        TurnoCaixaController.class,
        MovimentacaoCaixaController.class
})
@Import({
        SecurityConfig.class,
        SecurityFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        SecurityErrorWriter.class,
        GlobalExceptionHandler.class,
        CaixaControllerSecurityTest.JsonConfiguration.class
})
class CaixaControllerSecurityTest {

    @TestConfiguration
    static class JsonConfiguration {

        @Bean
        com.fasterxml.jackson.databind.ObjectMapper objectMapper() {
            return new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TokenConfig tokenConfig;

    @MockitoBean
    private UserPrincipalService userPrincipalService;

    @MockitoBean
    private CasoDeUsoTerminalCaixa casoDeUsoTerminalCaixa;

    @MockitoBean
    private CasoDeUsoTurnoCaixa casoDeUsoTurnoCaixa;

    @MockitoBean
    private CasoDeUsoMovimentacaoCaixa casoDeUsoMovimentacaoCaixa;

    @BeforeEach
    void configuraListagensVazias() {
        lenient().when(casoDeUsoTerminalCaixa.listar(isNull(), isNull(), anyInt(), anyInt()))
                .thenReturn(Page.empty());
        lenient().when(casoDeUsoTurnoCaixa.listar(
                        isNull(), isNull(), isNull(), isNull(), isNull(),
                        anyInt(), anyInt(), any(UUID.class), anyBoolean()))
                .thenReturn(Page.empty());
        lenient().when(casoDeUsoMovimentacaoCaixa.listar(
                        any(UUID.class), anyInt(), anyInt(), any(UUID.class), anyBoolean()))
                .thenReturn(Page.empty());
    }

    @Test
    void somenteAdminPodeListarTerminais() throws Exception {
        mockMvc.perform(get("/api/v1/cash-terminals")
                        .with(user(principal("admin", "ADMIN"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/cash-terminals")
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void caixaPodeListarPropriosTurnosEMovimentacoes() throws Exception {
        UUID turnoId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/cash-shifts")
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/cash-shifts/{turnoId}/movements", turnoId)
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isOk());
    }

    @Test
    void paginacaoInvalidaNaListagemDeTurnosRetornaBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/cash-shifts")
                        .param("size", "101")
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isBadRequest());
    }

    private static AuthConfig principal(String username, String role) {
        AuthConfig principal = mock(AuthConfig.class);
        when(principal.getId()).thenReturn(UUID.randomUUID());
        when(principal.getUsername()).thenReturn(username);
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_" + role)))
                .when(principal).getAuthorities();
        return principal;
    }
}
