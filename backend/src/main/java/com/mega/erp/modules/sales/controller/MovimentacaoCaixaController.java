package com.mega.erp.modules.sales.controller;

import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.modules.sales.dto.PaginaRespostaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoMovimentacaoCaixaDTO;
import com.mega.erp.modules.sales.dto.RespostaMovimentacaoCaixaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoMovimentacaoCaixa;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cash-shifts/{turnoId}/movements")
@Validated
@SecurityRequirement(name = "bearerAuth")
public class MovimentacaoCaixaController {

    private final CasoDeUsoMovimentacaoCaixa casoDeUsoMovimentacaoCaixa;

    public MovimentacaoCaixaController(CasoDeUsoMovimentacaoCaixa casoDeUsoMovimentacaoCaixa) {
        this.casoDeUsoMovimentacaoCaixa = casoDeUsoMovimentacaoCaixa;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(
            summary = "Registra sangria ou suprimento",
            description = "Somente em turno ABERTO; CAIXA pode movimentar apenas o próprio turno.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Movimentação registrada"),
            @ApiResponse(responseCode = "400", description = "Tipo, valor ou justificativa inválidos"),
            @ApiResponse(responseCode = "404", description = "Turno inexistente ou fora do escopo"),
            @ApiResponse(responseCode = "409", description = "Turno encerrado")
    })
    public ResponseEntity<RespostaMovimentacaoCaixaDTO> registrar(
            @PathVariable UUID turnoId,
            @Valid @RequestBody RequisicaoMovimentacaoCaixaDTO requisicao,
            @AuthenticationPrincipal AuthConfig principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                casoDeUsoMovimentacaoCaixa.registrar(
                        turnoId,
                        requisicao,
                        principal.getId(),
                        isAdmin(principal)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(summary = "Lista movimentações do turno", description = "Inclui histórico de turnos encerrados.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Página de movimentações"),
            @ApiResponse(responseCode = "400", description = "Paginação inválida"),
            @ApiResponse(responseCode = "404", description = "Turno inexistente ou fora do escopo")
    })
    public ResponseEntity<PaginaRespostaDTO<RespostaMovimentacaoCaixaDTO>> listar(
            @PathVariable UUID turnoId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal AuthConfig principal) {
        Page<RespostaMovimentacaoCaixaDTO> resultado = casoDeUsoMovimentacaoCaixa.listar(
                turnoId,
                page,
                size,
                principal.getId(),
                isAdmin(principal));
        return ResponseEntity.ok(PaginaRespostaDTO.from(resultado));
    }

    private boolean isAdmin(AuthConfig principal) {
        return principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
