package com.mega.erp.modules.sales.controller;

import com.mega.erp.modules.sales.dto.RequisicaoVendaDTO;
import com.mega.erp.modules.sales.dto.RespostaVendaDTO;
import com.mega.erp.modules.sales.dto.RequisicaoAtualizacaoStatusVendaDTO;
import com.mega.erp.modules.sales.dto.DetalheVendaDTO;
import com.mega.erp.modules.sales.dto.ResumoVendaDTO;
import com.mega.erp.modules.sales.dto.PaginaRespostaDTO;
import com.mega.erp.modules.sales.domain.StatusVenda;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoCriarVenda;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoConsultarVendas;
import com.mega.erp.modules.sales.ports.input.CasoDeUsoGerenciarVendaPendente;
import com.mega.erp.infra.security.config.AuthConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sales")
@Validated
@Tag(name = "Vendas", description = "Endpoints para processamento e consulta de pedidos/vendas")
@SecurityRequirement(name = "bearerAuth")
public class VendaController {

    private final CasoDeUsoCriarVenda casoDeUsoCriarVenda;
    private final CasoDeUsoConsultarVendas casoDeUsoConsultarVendas;
    private final CasoDeUsoGerenciarVendaPendente casoDeUsoGerenciarVendaPendente;

    public VendaController(
            CasoDeUsoCriarVenda casoDeUsoCriarVenda,
            CasoDeUsoConsultarVendas casoDeUsoConsultarVendas,
            CasoDeUsoGerenciarVendaPendente casoDeUsoGerenciarVendaPendente) {
        this.casoDeUsoCriarVenda = casoDeUsoCriarVenda;
        this.casoDeUsoConsultarVendas = casoDeUsoConsultarVendas;
        this.casoDeUsoGerenciarVendaPendente = casoDeUsoGerenciarVendaPendente;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(summary = "Registra uma nova venda", description = "Cria um novo pedido associando os itens (produtos) a um cliente.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Venda registrada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Corpo inválido ou chave Idempotency-Key ausente, vazia ou maior que 36 caracteres"),
            @ApiResponse(responseCode = "404", description = "Produto ou cliente não encontrado"),
            @ApiResponse(responseCode = "422", description = "Regra de negócio violada (ex: estoque insuficiente)"),
            @ApiResponse(responseCode = "409", description = "Conflito de Idempotência (requisição duplicada processada anteriormente)"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<RespostaVendaDTO> createSale(
            @Parameter(description = "Chave de idempotência (máximo 36 caracteres) para evitar duplicidade", required = true, example = "550e8400-e29b-41d4-a716-446655440000")
            @RequestHeader("Idempotency-Key")
            @NotBlank @Size(max = 36) String idempotencyKey,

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
    @Operation(summary = "Busca detalhes de uma venda", description = "ADMIN consulta qualquer venda; CAIXA consulta somente vendas dos próprios turnos.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Venda encontrada com itens, pagamentos e totais"),
            @ApiResponse(responseCode = "404", description = "Venda inexistente ou fora do escopo"),
            @ApiResponse(responseCode = "400", description = "UUID inválido"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<DetalheVendaDTO> getSaleById(
            @Parameter(description = "UUID da Venda", required = true)
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthConfig principal) {
        boolean administrador = principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(casoDeUsoConsultarVendas.buscarPorId(
                id,
                principal.getId(),
                administrador));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(
            summary = "Lista vendas paginadas",
            description = "Ordena por data/hora decrescente e UUID decrescente para desempate. ADMIN consulta todas; CAIXA somente os próprios turnos. Vendas canceladas são incluídas quando atendem aos filtros.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Página de resumos de vendas"),
            @ApiResponse(responseCode = "400", description = "Filtro ou paginação inválidos"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<PaginaRespostaDTO<ResumoVendaDTO>> listSales(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @Parameter(description = "Filtra pelo status real: PENDENTE, CONCLUIDA ou CANCELADA")
            @RequestParam(required = false) StatusVenda status,
            @Parameter(description = "Data/hora inicial inclusiva em ISO-8601")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @Parameter(description = "Data/hora final inclusiva em ISO-8601")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @Parameter(description = "Filtra pelo UUID do turno")
            @RequestParam(required = false) UUID shiftId,
            @AuthenticationPrincipal AuthConfig principal) {
        boolean administrador = principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(PaginaRespostaDTO.from(casoDeUsoConsultarVendas.listar(
                status,
                from,
                to,
                shiftId,
                page,
                size,
                principal.getId(),
                administrador)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(
            summary = "Edita venda pendente",
            description = "Substitui cliente, itens, pagamentos e valores de uma venda PENDENTE vinculada a turno ABERTO; os totais são recalculados.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Venda atualizada"),
            @ApiResponse(responseCode = "400", description = "Requisição inválida"),
            @ApiResponse(responseCode = "404", description = "Venda, produto ou cliente inexistente ou fora do escopo"),
            @ApiResponse(responseCode = "409", description = "Venda não está pendente ou turno já foi fechado"),
            @ApiResponse(responseCode = "422", description = "Regra de negócio violada")
    })
    public ResponseEntity<RespostaVendaDTO> updateSale(
            @PathVariable UUID id,
            @Valid @RequestBody RequisicaoVendaDTO request,
            @AuthenticationPrincipal AuthConfig principal) {
        return ResponseEntity.ok(casoDeUsoGerenciarVendaPendente.atualizar(
                id,
                request,
                principal.getId(),
                isAdmin(principal)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'CAIXA')")
    @Operation(
            summary = "Cancela venda pendente",
            description = "Somente CANCELADA com motivo é suportada sem integrar o estoque. CONCLUIDA aguarda a integração dos efeitos no estoque.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Venda pendente cancelada com auditoria"),
            @ApiResponse(responseCode = "400", description = "Status ou motivo inválido"),
            @ApiResponse(responseCode = "404", description = "Venda inexistente ou fora do escopo"),
            @ApiResponse(responseCode = "409", description = "Transição incompatível"),
            @ApiResponse(responseCode = "501", description = "Conclusão depende da integração com estoque"),
            @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<RespostaVendaDTO> updateSaleStatus(
            @Parameter(description = "UUID da Venda", required = true)
            @PathVariable UUID id,

            @Valid @RequestBody RequisicaoAtualizacaoStatusVendaDTO statusUpdateDTO,
            @AuthenticationPrincipal AuthConfig principal) {
        return ResponseEntity.ok(casoDeUsoGerenciarVendaPendente.transicionar(
                id,
                statusUpdateDTO,
                principal.getId(),
                isAdmin(principal)));
    }

    private boolean isAdmin(AuthConfig principal) {
        return principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}