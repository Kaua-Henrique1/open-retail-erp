package com.mega.erp.modules.sales.controller;

import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.dto.RespostaVendaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoStatusVendaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoCriarVenda;
import com.mega.erp.infra.security.config.AuthConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sales")
@Tag(name = "Vendas", description = "Endpoints para processamento e consulta de pedidos/vendas")
@SecurityRequirement(name = "bearerAuth")
public class VendaController {

    private final CasoDeUsoCriarVenda casoDeUsoCriarVenda;

    public VendaController(CasoDeUsoCriarVenda casoDeUsoCriarVenda) {
        this.casoDeUsoCriarVenda = casoDeUsoCriarVenda;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(summary = "Registra uma nova venda", description = "Cria um novo pedido associando os itens (produtos) a um cliente.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Venda registrada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Erro de validação (ex: payload inválido)"),
            @ApiResponse(responseCode = "422", description = "Regra de negócio violada (ex: estoque insuficiente)"),
            @ApiResponse(responseCode = "409", description = "Conflito de Idempotência (requisição duplicada processada anteriormente)"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<RespostaVendaDTO> createSale(
            @Parameter(description = "Chave de Idempotência para evitar registro/cobrança duplicada", required = true, example = "550e8400-e29b-41d4-a716-446655440000")
            @RequestHeader("Idempotency-Key") String idempotencyKey,

            @Valid @RequestBody RequisicaoVendaDTO request,
            @AuthenticationPrincipal AuthConfig principal) {

        RespostaVendaDTO resposta = casoDeUsoCriarVenda.executar(
                request,
                idempotencyKey,
                principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(summary = "Busca detalhes de uma venda", description = "Retorna os detalhes e o status atual de uma venda pelo ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Venda encontrada com sucesso"),
            @ApiResponse(responseCode = "404", description = "Venda não encontrada no sistema"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<RespostaVendaDTO> getSaleById(
            @Parameter(description = "UUID da Venda", required = true)
            @PathVariable UUID id) {

        // TODO: Chamar o ServicoVenda

        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(summary = "Atualiza o status da venda", description = "Altera o status de uma venda (ex: de PENDING para PAID).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Status atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Status enviado inválido"),
            @ApiResponse(responseCode = "404", description = "Venda não encontrada"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<RespostaVendaDTO> updateSaleStatus(
            @Parameter(description = "UUID da Venda", required = true)
            @PathVariable UUID id,

            @Valid @RequestBody RequisicaoAtualizacaoStatusVendaDTO statusUpdateDTO) {

        // TODO: Chamar o ServicoVenda

        return ResponseEntity.ok().build();
    }
}