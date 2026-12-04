package com.mega.erp.modules.stock.controller;

import com.mega.erp.infra.security.entity.Perfil;
import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.infra.security.config.SecurityConfig;
import com.mega.erp.infra.security.config.SecurityFilter;
import com.mega.erp.infra.exception.GlobalExceptionHandler;
import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.infra.security.handler.RestAccessDeniedHandler;
import com.mega.erp.infra.security.handler.RestAuthenticationEntryPoint;
import com.mega.erp.infra.security.handler.SecurityErrorWriter;
import com.mega.erp.infra.security.config.TokenConfig;
import com.mega.erp.infra.security.service.UserPrincipalService;
import com.mega.erp.modules.stock.domain.StatusCorrespondenciaEntrada;
import com.mega.erp.modules.stock.dto.confirm.RespostaConfirmacaoEntradaDTO;
import com.mega.erp.modules.stock.dto.preview.ItemPreviaXmlDTO;
import com.mega.erp.modules.stock.dto.preview.RespostaPreviaXmlDTO;
import com.mega.erp.modules.stock.exception.XmlInvalidoException;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoEntradaEstoque;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EntradaEstoqueController.class)
@Import({
        SecurityConfig.class,
        SecurityFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        SecurityErrorWriter.class,
        GlobalExceptionHandler.class,
        EntradaEstoqueControllerTest.ConfiguracaoJson.class
})
class EntradaEstoqueControllerTest {

    private static final String PREVIEW_URL = "/api/v1/stock/inbound/xml-preview";
    private static final String CONFIRM_URL = "/api/v1/stock/inbound/confirm";
    private static final String CONFIRM_JSON = """
            {
              "branchId": "f835c4ed-cb37-4ce0-95c2-c0e521f768c6",
              "originDocument": "NF-123",
              "items": [{
                "itemId": "2119ed26-f2b4-4dcf-a2f7-f316f4bccfe5",
                "quantityConfirmed": 5,
                "unitValue": 2.5
              }]
            }
            """;

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CasoDeUsoEntradaEstoque stockInboundUseCase;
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
    void preVisualizacaoValidaRetornaItensEncontradosENaoCadastrados() throws Exception {
        RespostaPreviaXmlDTO response = RespostaPreviaXmlDTO.builder()
                .readyForConfirmation(false)
                .items(List.of(
                        ItemPreviaXmlDTO.builder()
                                .barcode("7890000000001")
                                .xmlProductName("Encontrado")
                                .xmlQuantity(new BigDecimal("2"))
                                .matchStatus(StatusCorrespondenciaEntrada.MATCHED)
                                .systemItemId(UUID.randomUUID())
                                .build(),
                        ItemPreviaXmlDTO.builder()
                                .barcode("7890000000002")
                                .xmlProductName("Não cadastrado")
                                .xmlQuantity(new BigDecimal("3"))
                                .matchStatus(StatusCorrespondenciaEntrada.NOT_FOUND)
                                .build()))
                .build();
        when(stockInboundUseCase.processXmlPreview(any(MultipartFile.class))).thenReturn(response);

        mockMvc.perform(previewRequest(validXmlFile()).with(user("stockist").roles("STOCKIST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].matchStatus").value("MATCHED"))
                .andExpect(jsonPath("$.items[1].matchStatus").value("NOT_FOUND"));
    }

    @Test
    void preVisualizacaoRetornaRequisicaoInvalidaParaXmlVazioMalformadoOuSemItens() throws Exception {
        String[] payloads = {"", "<nfeProc><NFe>", "<nfeProc><NFe><infNFe/></NFe></nfeProc>"};
        for (String payload : payloads) {
            when(stockInboundUseCase.processXmlPreview(any(MultipartFile.class)))
                    .thenThrow(new XmlInvalidoException("O XML da NF-e é inválido"));
            mockMvc.perform(previewRequest(new MockMultipartFile(
                            "file", "nfe.xml", "application/xml", payload.getBytes()))
                            .with(user("stockist").roles("STOCKIST")))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.error").value("Bad Request"));
        }
    }

    @Test
    void preVisualizacaoRetornaErroPadronizadoQuandoArquivoNaoFoiEnviado() throws Exception {
        mockMvc.perform(multipart(PREVIEW_URL).with(user("stockist").roles("STOCKIST")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void confirmacaoValidaUsaIdDoUsuarioAutenticado() throws Exception {
        UUID userId = UUID.randomUUID();
        when(stockInboundUseCase.confirmInbound(any(), eq(userId)))
                .thenReturn(RespostaConfirmacaoEntradaDTO.builder()
                        .originDocument("NF-123")
                        .message("Entrada registrada com sucesso")
                        .totalItemsProcessed(1)
                        .build());

        mockMvc.perform(post(CONFIRM_URL)
                        .with(authentication(stockistAuthentication(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_JSON))
                .andExpect(status().isOk());

        verify(stockInboundUseCase).confirmInbound(any(), eq(userId));
    }

    @Test
    void confirmacaoRetornaEntidadeNaoProcessavelParaItemInexistente() throws Exception {
        when(stockInboundUseCase.confirmInbound(any(), any()))
                .thenThrow(new UnprocessableEntityException("Itens não encontrados"));

        mockMvc.perform(post(CONFIRM_URL)
                        .with(authentication(stockistAuthentication(UUID.randomUUID())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_JSON))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("Unprocessable Entity"));
    }

    @Test
    void perfilAdminAcessaPreVisualizacaoComSucesso() throws Exception {
        when(stockInboundUseCase.processXmlPreview(any(MultipartFile.class)))
                .thenReturn(RespostaPreviaXmlDTO.builder().items(List.of()).build());

        mockMvc.perform(previewRequest(validXmlFile()).with(authentication(adminAuthentication(UUID.randomUUID()))))
                .andExpect(status().isOk());
    }

    @Test
    void perfilAdminAcessaConfirmacaoComSucesso() throws Exception {
        when(stockInboundUseCase.confirmInbound(any(), any()))
                .thenReturn(RespostaConfirmacaoEntradaDTO.builder()
                        .originDocument("NF-123")
                        .message("Entrada registrada com sucesso")
                        .totalItemsProcessed(1)
                        .build());

        mockMvc.perform(post(CONFIRM_URL)
                        .with(authentication(adminAuthentication(UUID.randomUUID())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void confirmacaoRetornaErroPadronizadoParaRequisicaoInvalida() throws Exception {
        String invalidJson = """
                {
                  "branchId": null,
                  "originDocument": "",
                  "items": []
                }
                """;

        mockMvc.perform(post(CONFIRM_URL)
                        .with(authentication(stockistAuthentication(UUID.randomUUID())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void ambosEndpointsExigemAutenticacao() throws Exception {
        mockMvc.perform(previewRequest(validXmlFile()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        mockMvc.perform(post(CONFIRM_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void ambosEndpointsNegamAcessoAoPerfilCaixa() throws Exception {
        mockMvc.perform(previewRequest(validXmlFile()).with(user("cashier").roles("CAIXA")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        mockMvc.perform(post(CONFIRM_URL)
                        .with(user("cashier").roles("CAIXA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    private MockMultipartHttpServletRequestBuilder previewRequest(MockMultipartFile file) {
        return multipart(PREVIEW_URL).file(file);
    }

    private static MockMultipartFile validXmlFile() {
        return new MockMultipartFile("file", "nfe.xml", "application/xml",
                "<nfeProc><NFe><infNFe><det><prod/></det></infNFe></NFe></nfeProc>".getBytes());
    }

    private static UsernamePasswordAuthenticationToken stockistAuthentication(UUID userId) throws Exception {
        return principalAuthentication(userId, Perfil.STOCKIST);
    }

    private static UsernamePasswordAuthenticationToken adminAuthentication(UUID userId) throws Exception {
        return principalAuthentication(userId, Perfil.ADMIN);
    }

    private static UsernamePasswordAuthenticationToken principalAuthentication(UUID userId, Perfil perfil) throws Exception {
        Constructor<AuthConfig> constructor = AuthConfig.class.getDeclaredConstructor(
                UUID.class, String.class, String.class, Perfil.class, boolean.class);
        constructor.setAccessible(true);
        AuthConfig principal = constructor.newInstance(userId, "user@example.test", "hash", perfil, true);
        return UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name())));
    }
}
