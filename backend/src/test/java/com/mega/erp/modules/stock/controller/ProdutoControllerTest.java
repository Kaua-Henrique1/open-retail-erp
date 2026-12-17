package com.mega.erp.modules.stock.controller;

import com.mega.erp.infra.exception.UnprocessableEntityException;
import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.infra.security.config.JacksonConfig;
import com.mega.erp.infra.security.config.SecurityConfig;
import com.mega.erp.infra.security.config.SecurityFilter;
import com.mega.erp.infra.security.config.TokenConfig;
import com.mega.erp.infra.security.handler.RestAccessDeniedHandler;
import com.mega.erp.infra.security.handler.RestAuthenticationEntryPoint;
import com.mega.erp.infra.security.handler.SecurityErrorWriter;
import com.mega.erp.infra.security.service.UserPrincipalService;
import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.dto.RespostaProdutoComSaldoDTO;
import com.mega.erp.modules.stock.dto.RespostaProdutoDTO;
import com.mega.erp.modules.stock.exception.CodigoBarrasJaCadastradoException;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoCadastrarProduto;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoConsultaItem;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.DispatcherType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProdutoController.class)
@EnableSpringDataWebSupport
@Import({SecurityConfig.class, SecurityFilter.class, RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class, SecurityErrorWriter.class, JacksonConfig.class})
class ProdutoControllerTest {

    private static final String URL = "/api/v1/products";
    private static final UUID UTILIZADOR_ID = UUID.randomUUID();
    private static final String JSON = """
            {
              "companyId": "%s",
              "type": "PRODUTO",
              "name": "Arroz",
              "barcode": "7891234567890",
              "price": 29.90,
              "branchId": "%s",
              "quantity": 2.5
            }
            """.formatted(UUID.randomUUID(), UUID.randomUUID());

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CasoDeUsoCadastrarProduto cadastro;
    @MockitoBean
    private CasoDeUsoConsultaItem consulta;
    @MockitoBean
    private TokenConfig tokenConfig;
    @MockitoBean
    private UserPrincipalService userPrincipalService;

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "STOCKIST"})
    void retornaIdentificadorCadastradoParaPerfilAutorizado(String perfil) throws Exception {
        UUID itemId = UUID.randomUUID();
        when(cadastro.executar(any(), eq(UTILIZADOR_ID))).thenReturn(
                new RespostaProdutoDTO(itemId, "Arroz", "7891234567890", new BigDecimal("29.90")));

        mockMvc.perform(post(URL).with(perfil(perfil)).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(itemId.toString()))
                .andExpect(jsonPath("$.codigoBarras").value("7891234567890"));
    }

    @Test
    void exigeAutenticacao() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        verifyNoInteractions(cadastro);
    }

    @Test
    void negaCadastroAoCaixa() throws Exception {
        mockMvc.perform(post(URL).with(perfil("CAIXA")).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(cadastro);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{", "quantidade-negativa", "tipo-invalido"})
    void padronizaErrosDeCorpo(String caso) throws Exception {
        String corpo = switch (caso) {
            case "quantidade-negativa" -> JSON.replace("2.5", "-2.5");
            case "tipo-invalido" -> JSON.replace("PRODUTO", "OUTRO");
            default -> caso;
        };
        mockMvc.perform(post(URL).with(perfil("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(cadastro);
    }

    @Test
    void padronizaErrosDeDominio() throws Exception {
        when(cadastro.executar(any(), eq(UTILIZADOR_ID)))
                .thenThrow(new EntityNotFoundException("Filial não encontrada"))
                .thenThrow(new CodigoBarrasJaCadastradoException(null))
                .thenThrow(new UnprocessableEntityException("Saldo inicial exige controle de estoque"));

        for (int statusEsperado : List.of(404, 409, 422)) {
            mockMvc.perform(post(URL).with(perfil("STOCKIST")).contentType(MediaType.APPLICATION_JSON).content(JSON))
                    .andExpect(status().is(statusEsperado))
                    .andExpect(jsonPath("$.status").value(statusEsperado))
                    .andExpect(jsonPath("$.path").value(URL));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "STOCKIST", "CAIXA"})
    void listaCatalogoComPaginacaoPadraoParaPerfisAutorizados(String perfil) throws Exception {
        PageRequest pagina = PageRequest.of(0, 20, Sort.by("nome"));
        when(consulta.listarProdutos(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), eq(pagina)))
                .thenReturn(new PageImpl<>(List.of(produtoComSaldo(UUID.randomUUID())), pagina, 1));

        mockMvc.perform(get(URL).with(perfil(perfil)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].saldoAtual").value(2.5))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void encaminhaFiltrosEPaginacaoPersonalizada() throws Exception {
        UUID categoriaId = UUID.randomUUID();
        UUID filialId = UUID.randomUUID();
        PageRequest pagina = PageRequest.of(1, 5, Sort.by(Sort.Direction.DESC, "nome"));
        when(consulta.listarProdutos("ar", "7891234567890", categoriaId, TipoItem.PRODUTO, filialId, true, pagina))
                .thenReturn(new PageImpl<>(List.of(), pagina, 0));

        mockMvc.perform(get(URL).with(perfil("CAIXA"))
                        .param("nome", "ar").param("ean", "7891234567890")
                        .param("categoriaId", categoriaId.toString()).param("tipo", "PRODUTO")
                        .param("filialId", filialId.toString()).param("apenasComEstoque", "true")
                        .param("page", "1").param("size", "5").param("sort", "nome,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page.number").value(1));
    }

    @Test
    void consultaDetalheComFilialEPadronizaProdutoInexistente() throws Exception {
        UUID itemId = UUID.randomUUID();
        UUID filialId = UUID.randomUUID();
        when(consulta.buscarProdutoPorId(itemId, filialId)).thenReturn(produtoComSaldo(itemId));
        when(consulta.buscarProdutoPorId(itemId, null))
                .thenThrow(new EntityNotFoundException("Produto não encontrado"));

        mockMvc.perform(get(URL + "/{id}", itemId).with(perfil("CAIXA")).param("filialId", filialId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(itemId.toString()))
                .andExpect(jsonPath("$.saldoAtual").value(2.5));
        mockMvc.perform(get(URL + "/{id}", itemId).with(perfil("STOCKIST")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Produto não encontrado"));
    }

    @Test
    void protegeAsConsultas() throws Exception {
        for (String caminho : List.of(URL, URL + "/" + UUID.randomUUID())) {
            mockMvc.perform(get(caminho)).andExpect(status().isUnauthorized());
            mockMvc.perform(get(caminho).with(perfil("OUTRO"))).andExpect(status().isForbidden());
        }
        verifyNoInteractions(consulta);
    }

    @Test
    void permiteDespachoInternoDeErroSemLiberarAcessoDireto() throws Exception {
        mockMvc.perform(get("/error").with(request -> {
                    request.setDispatcherType(DispatcherType.ERROR);
                    return request;
                }))
                .andExpect(status().isInternalServerError());
        mockMvc.perform(get("/error"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void padronizaParametrosInvalidosDaConsulta() throws Exception {
        mockMvc.perform(get(URL).with(perfil("CAIXA")).param("tipo", "OUTRO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parâmetro inválido: tipo"));
        mockMvc.perform(get(URL + "/invalid").with(perfil("CAIXA")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parâmetro inválido: id"));
        verifyNoInteractions(consulta);
    }

    private static RespostaProdutoComSaldoDTO produtoComSaldo(UUID itemId) {
        return new RespostaProdutoComSaldoDTO(itemId, "Arroz", "7891234567890", null, null, "PRODUTO",
                new BigDecimal("29.90"), null, null, null, true, new BigDecimal("2.5"));
    }

    private static RequestPostProcessor perfil(String perfil) {
        AuthConfig principal = mock(AuthConfig.class);
        when(principal.getId()).thenReturn(UTILIZADOR_ID);
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + perfil))));
    }
}
