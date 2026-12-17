package com.mega.erp.modules.sales.controller;

import com.mega.erp.modules.sales.dto.RequisicaoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtivoTerminalCaixaDTO;
import com.mega.erp.modules.sales.dto.PaginaRespostaDTO;
import com.mega.erp.modules.sales.dto.RespostaTerminalCaixaDTO;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoTerminalCaixa;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cash-terminals")
@SecurityRequirement(name = "bearerAuth")
@Validated
public class TerminalCaixaController {

    private final CasoDeUsoTerminalCaixa casoDeUsoTerminalCaixa;

    public TerminalCaixaController(CasoDeUsoTerminalCaixa casoDeUsoTerminalCaixa) {
        this.casoDeUsoTerminalCaixa = casoDeUsoTerminalCaixa;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cadastra terminal de caixa", description = "Cria um terminal ativo para a filial informada.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Terminal cadastrado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Apenas ADMIN pode cadastrar terminais")
    })
    public ResponseEntity<RespostaTerminalCaixaDTO> criar(
            @Valid @RequestBody RequisicaoTerminalCaixaDTO requisicao) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(casoDeUsoTerminalCaixa.criar(requisicao));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lista terminais", description = "ADMIN pode filtrar por filial e estado ativo.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Página de terminais"),
            @ApiResponse(responseCode = "400", description = "Filtro ou paginação inválidos")
    })
    public ResponseEntity<PaginaRespostaDTO<RespostaTerminalCaixaDTO>> listar(
            @RequestParam(required = false) UUID filialId,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<RespostaTerminalCaixaDTO> resultado =
                casoDeUsoTerminalCaixa.listar(filialId, ativo, page, size);
        return ResponseEntity.ok(PaginaRespostaDTO.from(resultado));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consulta terminal por UUID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Terminal encontrado"),
            @ApiResponse(responseCode = "404", description = "Terminal inexistente")
    })
    public ResponseEntity<RespostaTerminalCaixaDTO> buscar(@PathVariable UUID id) {
        return ResponseEntity.ok(casoDeUsoTerminalCaixa.buscar(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualiza dados do terminal")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Terminal atualizado"),
            @ApiResponse(responseCode = "404", description = "Terminal ou filial inexistente"),
            @ApiResponse(responseCode = "409", description = "Terminal não pode ser transferido com turno aberto")
    })
    public ResponseEntity<RespostaTerminalCaixaDTO> atualizar(
            @PathVariable UUID id,
            @Valid @RequestBody RequisicaoAtualizacaoTerminalCaixaDTO requisicao) {
        return ResponseEntity.ok(casoDeUsoTerminalCaixa.atualizar(id, requisicao));
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativa ou inativa terminal")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Estado do terminal atualizado"),
            @ApiResponse(responseCode = "404", description = "Terminal inexistente"),
            @ApiResponse(responseCode = "409", description = "Terminal não pode ser inativado com turno aberto")
    })
    public ResponseEntity<RespostaTerminalCaixaDTO> definirAtivo(
            @PathVariable UUID id,
            @Valid @RequestBody RequisicaoAtivoTerminalCaixaDTO requisicao) {
        return ResponseEntity.ok(casoDeUsoTerminalCaixa.definirAtivo(id, requisicao));
    }
}
