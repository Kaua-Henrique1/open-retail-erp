package com.mega.erp.modules.sales.controller;

import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.modules.sales.dto.RequisicaoAberturaTurnoDTO;
import com.mega.erp.modules.sales.dto.RequisicaoFechamentoTurnoDTO;
import com.mega.erp.modules.sales.dto.RespostaTurnoCaixaDTO;
import com.mega.erp.modules.sales.dto.PaginaRespostaDTO;
import com.mega.erp.modules.sales.domain.StatusTurno;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoTurnoCaixa;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;
@RestController
@RequestMapping("/api/v1/cash-shifts")
@Validated
@SecurityRequirement(name = "bearerAuth")
public class TurnoCaixaController {

    private final CasoDeUsoTurnoCaixa casoDeUsoTurnoCaixa;

    public TurnoCaixaController(CasoDeUsoTurnoCaixa casoDeUsoTurnoCaixa) {
        this.casoDeUsoTurnoCaixa = casoDeUsoTurnoCaixa;
    }

    @PostMapping("/open")
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(summary = "Abre turno de caixa", description = "Abre um turno em terminal ativo para o operador autenticado.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Turno aberto"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Terminal inexistente"),
            @ApiResponse(responseCode = "409", description = "Operador ou terminal já possui turno aberto"),
            @ApiResponse(responseCode = "422", description = "Terminal inativo"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<RespostaTurnoCaixaDTO> abrir(
            @Valid @RequestBody RequisicaoAberturaTurnoDTO requisicao,
            @AuthenticationPrincipal AuthConfig principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(casoDeUsoTurnoCaixa.abrir(requisicao, principal.getId()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(
            summary = "Lista turnos de caixa",
            description = "ADMIN consulta todos e pode filtrar por operador; CAIXA consulta somente os próprios turnos.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Página de turnos"),
            @ApiResponse(responseCode = "400", description = "Filtro ou paginação inválidos")
    })
    public ResponseEntity<PaginaRespostaDTO<RespostaTurnoCaixaDTO>> listar(
            @RequestParam(required = false) StatusTurno status,
            @RequestParam(required = false) UUID terminalId,
            @RequestParam(required = false) UUID operadorId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal AuthConfig principal) {
        boolean administrador = isAdmin(principal);
        Page<RespostaTurnoCaixaDTO> resultado = casoDeUsoTurnoCaixa.listar(
                status,
                terminalId,
                operadorId,
                from,
                to,
                page,
                size,
                principal.getId(),
                administrador);
        return ResponseEntity.ok(PaginaRespostaDTO.from(resultado));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(summary = "Consulta turno por UUID", description = "CAIXA só consulta turno próprio; ADMIN pode consultar qualquer turno.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Turno encontrado"),
            @ApiResponse(responseCode = "404", description = "Turno inexistente ou fora do escopo")
    })
    public ResponseEntity<RespostaTurnoCaixaDTO> buscar(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthConfig principal) {
        return ResponseEntity.ok(casoDeUsoTurnoCaixa.buscar(
                id, principal.getId(), isAdmin(principal)));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(
            summary = "Fecha turno de caixa",
            description = "Calcula saldo inicial mais movimentações de caixa registradas; pagamentos de vendas pendentes não são efeitos financeiros confirmados.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Turno fechado com status FECHADO ou COM_QUEBRA"),
            @ApiResponse(responseCode = "400", description = "Saldo declarado inválido"),
            @ApiResponse(responseCode = "404", description = "Turno inexistente ou fora do escopo"),
            @ApiResponse(responseCode = "409", description = "Turno já encerrado")
    })
    public ResponseEntity<RespostaTurnoCaixaDTO> fechar(
            @PathVariable UUID id,
            @Valid @RequestBody RequisicaoFechamentoTurnoDTO requisicao,
            @AuthenticationPrincipal AuthConfig principal) {
        return ResponseEntity.ok(casoDeUsoTurnoCaixa.fechar(
                id, requisicao, principal.getId(), isAdmin(principal)));
    }

    private boolean isAdmin(AuthConfig principal) {
        return principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
