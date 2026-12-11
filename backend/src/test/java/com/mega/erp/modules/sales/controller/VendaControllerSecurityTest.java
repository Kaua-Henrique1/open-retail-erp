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
import com.mega.erp.modules.sales.ports.input.CasoDeUsoCriarVenda;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoConsultarVendas;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoGerenciarVendaPendente;
import com.mega.erp.infra.exception.NotImplementedApiException;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoStatusVendaDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.data.domain.Page;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;


import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

@WebMvcTest(VendaController.class)
@Import({
        SecurityConfig.class,
        SecurityFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        SecurityErrorWriter.class,
        GlobalExceptionHandler.class
})
class VendaControllerSecurityTest {

    @TestConfiguration
    static class JsonConfiguration {

        @Bean
        com.fasterxml.jackson.databind.ObjectMapper objectMapper() {
            return new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
        }
    }

    private static final UUID SALE_ID = UUID.randomUUID();
    private static final String SALE_JSON = """
            {
              "items": [{"productId": "f835c4ed-cb37-4ce0-95c2-c0e521f768c6", "quantity": 1}],
              "payments": [{"method": "DINHEIRO", "amount": 10}]
            }
            """;
    private static final String STATUS_JSON = """
            {"status": "CONCLUIDA"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TokenConfig tokenConfig;

    @MockitoBean
    private UserPrincipalService userPrincipalService;

    @MockitoBean
    private CasoDeUsoCriarVenda casoDeUsoCriarVenda;

    @MockitoBean
    private CasoDeUsoConsultarVendas casoDeUsoConsultarVendas;

    @MockitoBean
    private CasoDeUsoGerenciarVendaPendente casoDeUsoGerenciarVendaPendente;

    @BeforeEach
    void configuraPaginaVaziaPadrao() {
        lenient().when(casoDeUsoConsultarVendas.listar(
                any(), any(), any(), any(), anyInt(), anyInt(), any(UUID.class), anyBoolean()))
                .thenReturn(Page.empty());
    }

    @Test
    void perfilCaixaAcessaTodasAsRotasDeVendas() throws Exception {
        for (MockHttpServletRequestBuilder request : salesRequests()) {
            mockMvc.perform(request.with(user(principal("cashier", "CAIXA"))))
                    .andExpect(status().is2xxSuccessful());
        }
    }

    @Test
    void perfilAdminAcessaTodasAsRotasDeVendas() throws Exception {
        for (MockHttpServletRequestBuilder request : salesRequests()) {
            mockMvc.perform(request.with(user(principal("admin", "ADMIN"))))
                    .andExpect(status().is2xxSuccessful());
        }
    }

    @Test
    void perfilStockistRecebeForbiddenEmTodasAsRotasDeVendas() throws Exception {
        for (MockHttpServletRequestBuilder request : salesRequests()) {
            mockMvc.perform(request.with(user(principal("stockist", "STOCKIST"))))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void todasAsRotasDeVendasExigemAutenticacao() throws Exception {
        for (MockHttpServletRequestBuilder request : salesRequests()) {
            mockMvc.perform(request)
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void parametrosDeListagemInvalidosRetornamBadRequestPadronizado() throws Exception {
        mockMvc.perform(get("/api/v1/sales")
                        .param("page", "-1")
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void uuidInvalidoRetornaBadRequestPadronizado() throws Exception {
        mockMvc.perform(get("/api/v1/sales/{id}", "nao-e-uuid")
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void paginaVaziaRetornaRespostaTipada() throws Exception {
        when(casoDeUsoConsultarVendas.listar(
                isNull(), isNull(), isNull(), isNull(), eq(0), eq(20), any(UUID.class), eq(false)))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/sales")
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void chaveIdempotenciaAcimaDoLimiteRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/sales")
                        .header("Idempotency-Key", "a".repeat(37))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SALE_JSON)
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void conclusaoSemIntegracaoDeEstoqueRetorna501() throws Exception {
        when(casoDeUsoGerenciarVendaPendente.transicionar(
                eq(SALE_ID),
                any(RequisicaoAtualizacaoStatusVendaDTO.class),
                any(UUID.class),
                eq(false)))
                .thenThrow(new NotImplementedApiException("Integracao com estoque pendente"));

        mockMvc.perform(patch("/api/v1/sales/{id}/status", SALE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(STATUS_JSON)
                        .with(user(principal("cashier", "CAIXA"))))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.status").value(501));
    }

    private static List<MockHttpServletRequestBuilder> salesRequests() {
        return List.of(
                post("/api/v1/sales")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SALE_JSON),
                put("/api/v1/sales/{id}", SALE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SALE_JSON),
                get("/api/v1/sales"),
                get("/api/v1/sales/{id}", SALE_ID)
        );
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
