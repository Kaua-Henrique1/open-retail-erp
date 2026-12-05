package com.mega.erp.modules.stock.controller;

import com.mega.erp.infra.exception.GlobalExceptionHandler;
import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.infra.security.config.SecurityConfig;
import com.mega.erp.infra.security.config.SecurityFilter;
import com.mega.erp.infra.security.config.TokenConfig;
import com.mega.erp.infra.security.entity.Perfil;
import com.mega.erp.infra.security.handler.RestAccessDeniedHandler;
import com.mega.erp.infra.security.handler.RestAuthenticationEntryPoint;
import com.mega.erp.infra.security.handler.SecurityErrorWriter;
import com.mega.erp.infra.security.service.UserPrincipalService;
import com.mega.erp.modules.stock.domain.MotivoBaixa;
import com.mega.erp.modules.stock.dto.writeoff.RespostaBaixaEstoqueDTO;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoBaixaEstoque;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BaixaEstoqueController.class)
@Import({
        SecurityConfig.class,
        SecurityFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        SecurityErrorWriter.class,
        GlobalExceptionHandler.class,
        BaixaEstoqueControllerTest.ConfiguracaoJson.class
})
class BaixaEstoqueControllerTest {

    private static final String URL = "/api/v1/stock/write-off";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CasoDeUsoBaixaEstoque casoDeUsoBaixaEstoque;
    @MockitoBean
    private TokenConfig tokenConfig;
    @MockitoBean
    private UserPrincipalService userPrincipalService;

    @TestConfiguration
    static class ConfiguracaoJson {
        @Bean
        com.fasterxml.jackson.databind.ObjectMapper objectMapper() {
            return new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
        }
    }

    @Test
    void baixaValidaRetorna200ComUsuarioAutenticado() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        RespostaBaixaEstoqueDTO response = new RespostaBaixaEstoqueDTO(
                UUID.randomUUID(), itemId, branchId, 2,
                new BigDecimal("5"), new BigDecimal("3"),
                MotivoBaixa.PERDA, userId, LocalDateTime.now());
        when(casoDeUsoBaixaEstoque.execute(any(), eq(userId))).thenReturn(response);

        mockMvc.perform(post(URL)
                        .with(authentication(stockistAuthentication(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload(itemId, branchId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newBalance").value(3));
    }

    @Test
    void payloadInvalidoRetorna400() throws Exception {
        mockMvc.perform(post(URL)
                        .with(authentication(stockistAuthentication(UUID.randomUUID())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": null,
                                  "quantity": 0,
                                  "reason": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void endpointExigeAutenticacao() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload(UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void perfilCaixaNaoPodeBaixarEstoque() throws Exception {
        mockMvc.perform(post(URL)
                        .with(user("cashier").roles("CAIXA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload(UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isForbidden());
    }

    private static String validPayload(UUID itemId, UUID branchId) {
        return """
                {
                  "productId": "%s",
                  "quantity": 2,
                  "reason": "PERDA",
                  "branchId": "%s"
                }
                """.formatted(itemId, branchId);
    }

    private static UsernamePasswordAuthenticationToken stockistAuthentication(UUID userId) throws Exception {
        Constructor<AuthConfig> constructor = AuthConfig.class.getDeclaredConstructor(
                UUID.class, String.class, String.class, Perfil.class, boolean.class);
        constructor.setAccessible(true);
        AuthConfig principal = constructor.newInstance(
                userId, "stockist@example.test", "hash", Perfil.STOCKIST, true);
        return UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_STOCKIST")));
    }
}
