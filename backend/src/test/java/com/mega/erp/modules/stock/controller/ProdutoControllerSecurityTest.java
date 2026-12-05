package com.mega.erp.modules.stock.controller;

import com.mega.erp.infra.exception.GlobalExceptionHandler;
import com.mega.erp.infra.security.config.SecurityConfig;
import com.mega.erp.infra.security.config.SecurityFilter;
import com.mega.erp.infra.security.config.TokenConfig;
import com.mega.erp.infra.security.handler.RestAccessDeniedHandler;
import com.mega.erp.infra.security.handler.RestAuthenticationEntryPoint;
import com.mega.erp.infra.security.handler.SecurityErrorWriter;
import com.mega.erp.infra.security.service.UserPrincipalService;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoConsultaItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProdutoController.class)
@Import({
        SecurityConfig.class,
        SecurityFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        SecurityErrorWriter.class,
        GlobalExceptionHandler.class,
        ProdutoControllerSecurityTest.JsonConfiguration.class
})
class ProdutoControllerSecurityTest {

    private static final String PRODUCT_BY_EAN_URL = "/api/v1/products/ean/7890000000001";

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
    private CasoDeUsoConsultaItem casoDeUsoConsultaItem;

    @MockitoBean
    private TokenConfig tokenConfig;

    @MockitoBean
    private UserPrincipalService userPrincipalService;

    @Test
    void perfisAdminStockistECaixaPodemConsultarProdutoPorEan() throws Exception {
        for (String role : new String[]{"ADMIN", "STOCKIST", "CAIXA"}) {
            mockMvc.perform(get(PRODUCT_BY_EAN_URL).with(user("user").roles(role)))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void perfilSemPermissaoRecebeForbidden() throws Exception {
        mockMvc.perform(get(PRODUCT_BY_EAN_URL).with(user("user").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void consultaPorEanExigeAutenticacao() throws Exception {
        mockMvc.perform(get(PRODUCT_BY_EAN_URL))
                .andExpect(status().isUnauthorized());
    }
}
