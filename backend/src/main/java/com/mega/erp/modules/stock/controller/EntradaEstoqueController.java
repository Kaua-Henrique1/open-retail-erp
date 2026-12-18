
    package com.mega.erp.modules.stock.controller;

    import com.mega.erp.infra.security.config.AuthConfig;
    import com.mega.erp.modules.stock.dto.confirm.RequisicaoConfirmacaoEntradaDTO;
    import com.mega.erp.modules.stock.dto.confirm.RespostaConfirmacaoEntradaDTO;
    import com.mega.erp.modules.stock.dto.preview.RespostaPreviaXmlDTO;
    import com.mega.erp.modules.stock.ports.input.CasoDeUsoEntradaEstoque;
    import io.swagger.v3.oas.annotations.Operation;
    import io.swagger.v3.oas.annotations.responses.ApiResponse;
    import io.swagger.v3.oas.annotations.responses.ApiResponses;
    import io.swagger.v3.oas.annotations.security.SecurityRequirement;
    import io.swagger.v3.oas.annotations.tags.Tag;
    import jakarta.validation.Valid;
    import org.springframework.http.MediaType;
    import org.springframework.http.ResponseEntity;
    import org.springframework.security.access.prepost.PreAuthorize;
    import org.springframework.security.core.annotation.AuthenticationPrincipal;
    import org.springframework.web.bind.annotation.RequestParam;
    import org.springframework.web.bind.annotation.PostMapping;
    import org.springframework.web.bind.annotation.RequestBody;
    import org.springframework.web.bind.annotation.RequestMapping;
    import org.springframework.web.bind.annotation.RestController;
    import org.springframework.web.multipart.MultipartFile;

    @RestController
    @RequestMapping("/api/v1/stock/inbound")
    @Tag(name = "Stock Inbound", description = "Operações de entrada e recebimento de mercadorias no estoque")
    @SecurityRequirement(name = "bearerAuth")
    public class EntradaEstoqueController {

        private final CasoDeUsoEntradaEstoque stockInboundUseCase;

        public EntradaEstoqueController(CasoDeUsoEntradaEstoque stockInboundUseCase) {
            this.stockInboundUseCase = stockInboundUseCase;
        }

        @Operation(
                summary = "Pré-visualizar entrada a partir de XML",
                description = "Analisa os itens da NF-e e indica quais produtos estão cadastrados.")
        @ApiResponses(value = {
                @ApiResponse(responseCode = "200", description = "Preview processado"),
                @ApiResponse(responseCode = "400", description = "Arquivo vazio ou XML inválido"),
                @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
                @ApiResponse(responseCode = "403", description = "Acesso negado")
        })
        @PostMapping(value = "/xml-preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        @PreAuthorize("hasAnyRole('ADMIN', 'STOCKIST')")
        public ResponseEntity<RespostaPreviaXmlDTO> processXmlPreview(
                @RequestParam("file") MultipartFile file
        ) {
            return ResponseEntity.ok(stockInboundUseCase.processXmlPreview(file));
        }

        @Operation(summary = "Confirmar entrada de estoque", description = "Registra a entrada de itens no estoque (requer ADMIN ou STOCKIST).")
        @ApiResponses(value = {
                @ApiResponse(responseCode = "200", description = "Entrada confirmada"),
                @ApiResponse(responseCode = "400", description = "Dados inválidos"),
                @ApiResponse(responseCode = "401", description = "Autenticação necessária"),
                @ApiResponse(responseCode = "403", description = "Acesso negado"),
                @ApiResponse(responseCode = "404", description = "Recurso não encontrado"),
                @ApiResponse(responseCode = "409", description = "Já existe uma entrada de compra para o documento"),
                @ApiResponse(responseCode = "422", description = "Produto não encontrado")
        })
        @PostMapping("/confirm")
        @PreAuthorize("hasAnyRole('ADMIN', 'STOCKIST')")
        public RespostaConfirmacaoEntradaDTO confirmInbound(
                @Valid @RequestBody RequisicaoConfirmacaoEntradaDTO request,
                @AuthenticationPrincipal AuthConfig principal
        ) {
            return stockInboundUseCase.confirmInbound(request, principal.getId());
        }
    }
