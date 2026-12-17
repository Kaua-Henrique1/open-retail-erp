package com.mega.erp.modules.stock.controller;

import com.mega.erp.infra.exception.ApiErrorResponse;
import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.modules.stock.domain.TipoItem;
import com.mega.erp.modules.stock.dto.RequisicaoProdutoDTO;
import com.mega.erp.modules.stock.dto.RespostaProdutoComSaldoDTO;
import com.mega.erp.modules.stock.dto.RespostaProdutoDTO;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoCadastrarProduto;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoConsultaItem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Estoque / Produtos", description = "Endpoints para gerenciamento de catálogo de produtos e saldos de estoque")
@SecurityRequirement(name = "bearerAuth")
public class ProdutoController {

    private final CasoDeUsoConsultaItem casoDeUsoConsultaItem;
    private final CasoDeUsoCadastrarProduto casoDeUsoCadastrarProduto;

    public ProdutoController(CasoDeUsoConsultaItem casoDeUsoConsultaItem,
                             CasoDeUsoCadastrarProduto casoDeUsoCadastrarProduto) {
        this.casoDeUsoConsultaItem = casoDeUsoConsultaItem;
        this.casoDeUsoCadastrarProduto = casoDeUsoCadastrarProduto;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STOCKIST')")
    @Operation(summary = "Cadastrar um novo produto",
            description = "Registra o item com EAN opcional e único no catálogo. "
                    + "Quando informado, o saldo positivo é lançado como ajuste inicial de inventário, sem custo informado.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Produto cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Corpo da requisição inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Empresa, categoria ou filial não encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Código de barras já cadastrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Empresa incompatível ou saldo inicial não permitido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<RespostaProdutoDTO> createProduct(
            @Valid @RequestBody RequisicaoProdutoDTO dto,
            @AuthenticationPrincipal AuthConfig principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(casoDeUsoCadastrarProduto.executar(dto, principal.getId()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STOCKIST', 'CAIXA')")
    @Operation(summary = "Listar itens do catálogo com saldo",
            description = "Retorna produtos e serviços paginados. Sem filial, o saldo é consolidado para cada item.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catálogo consultado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros de consulta inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public PagedModel<RespostaProdutoComSaldoDTO> listarProdutos(
            @Parameter(description = "Trecho do nome, sem distinção entre maiúsculas e minúsculas")
            @RequestParam(required = false) String nome,
            @Parameter(description = "Código de barras exato")
            @RequestParam(required = false) String ean,
            @Parameter(description = "Identificador da categoria")
            @RequestParam(required = false) UUID categoriaId,
            @Parameter(description = "Tipo de item do catálogo")
            @RequestParam(required = false) TipoItem tipo,
            @Parameter(description = "Identificador da filial cujo saldo será consultado")
            @RequestParam(required = false) UUID filialId,
            @Parameter(description = "Se verdadeiro, retorna somente itens com saldo positivo no recorte consultado")
            @RequestParam(required = false) Boolean apenasComEstoque,
            @ParameterObject @PageableDefault(size = 20, sort = "nome") Pageable pageable) {
        return new PagedModel<>(casoDeUsoConsultaItem.listarProdutos(
                nome, ean, categoriaId, tipo, filialId, apenasComEstoque, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STOCKIST', 'CAIXA')")
    @Operation(summary = "Buscar item do catálogo por identificador",
            description = "Retorna os dados do item e o saldo da filial solicitada ou o saldo consolidado.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Produto encontrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public RespostaProdutoComSaldoDTO buscarProdutoPorId(
            @Parameter(description = "Identificador do item") @PathVariable UUID id,
            @Parameter(description = "Identificador da filial cujo saldo será consultado")
            @RequestParam(required = false) UUID filialId) {
        return casoDeUsoConsultaItem.buscarProdutoPorId(id, filialId);
    }

    @GetMapping("/ean/{barcode}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STOCKIST', 'CAIXA')")
    @Operation(summary = "Buscar produto por Código de Barras (EAN)", description = "Endpoint otimizado para o módulo de PDV e leitor de código de barras.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Produto encontrado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Produto não localizado no banco de dados"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<RespostaProdutoDTO> getByBarcode(@PathVariable String barcode) {
        return ResponseEntity.ok(casoDeUsoConsultaItem.getProductByEan(barcode));
    }
}
