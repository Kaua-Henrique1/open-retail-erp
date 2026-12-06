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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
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

    private static List<MockHttpServletRequestBuilder> salesRequests() {
        return List.of(
                post("/api/v1/sales")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SALE_JSON),
                get("/api/v1/sales/{id}", SALE_ID),
                patch("/api/v1/sales/{id}/status", SALE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(STATUS_JSON)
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
