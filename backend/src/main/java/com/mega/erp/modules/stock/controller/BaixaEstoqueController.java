package com.mega.erp.modules.stock.controller;

import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.modules.stock.dto.writeoff.RequisicaoBaixaEstoqueDTO;
import com.mega.erp.modules.stock.dto.writeoff.RespostaBaixaEstoqueDTO;
import com.mega.erp.modules.stock.ports.input.CasoDeUsoBaixaEstoque;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stock")
@Tag(name = "Baixa de Estoque", description = "Operações de baixa manual de mercadorias")
@SecurityRequirement(name = "bearerAuth")
public class BaixaEstoqueController {

    private final CasoDeUsoBaixaEstoque casoDeUsoBaixaEstoque;

    public BaixaEstoqueController(CasoDeUsoBaixaEstoque casoDeUsoBaixaEstoque) {
        this.casoDeUsoBaixaEstoque = casoDeUsoBaixaEstoque;
    }

    @PostMapping("/write-off")
    @PreAuthorize("hasAnyRole('ADMIN', 'STOCKIST')")
    @Operation(
            summary = "Registrar baixa de estoque",
            description = "Decrementa o saldo e registra uma movimentação de auditoria.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Baixa realizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Payload inválido"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Sem permissão"),
            @ApiResponse(responseCode = "404", description = "Produto ou saldo não encontrado"),
            @ApiResponse(responseCode = "422", description = "Saldo insuficiente")
    })
    public ResponseEntity<RespostaBaixaEstoqueDTO> writeOff(
            @Valid @RequestBody RequisicaoBaixaEstoqueDTO request,
            @AuthenticationPrincipal AuthConfig principal
    ) {
        RespostaBaixaEstoqueDTO response =
                casoDeUsoBaixaEstoque.execute(request, principal.getId());
        return ResponseEntity.ok(response);
    }
}
