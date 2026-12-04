package com.mega.erp.modules.stock.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "movimentacao_estoque")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MovimentacaoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "filial_id", nullable = false)
    private UUID branchId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "lote_id")
    private UUID batchId;

    @Column(name = "utilizador_id", nullable = false)
    private UUID userId;

    @Column(name = "pessoa_id")
    private UUID personId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_movimento", nullable = false, length = 20)
    private TipoMovimentacao type;

    @Enumerated(EnumType.STRING)
    @Column(name = "motivo_operacao", nullable = false, length = 50)
    private MotivoOperacao reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "motivo_baixa", length = 30)
    private MotivoBaixa motivoBaixa;

    @Column(name = "documento_origem", length = 100)
    private String originDocument;

    @Column(name = "quantidade", nullable = false, precision = 15, scale = 4)
    private BigDecimal quantity;

    @Column(name = "saldo_anterior", nullable = false, precision = 15, scale = 4)
    private BigDecimal previousBalance;

    @Column(name = "saldo_atual", nullable = false, precision = 15, scale = 4)
    private BigDecimal currentBalance;

    @Column(name = "valor_unitario_movimento", nullable = false, precision = 15, scale = 4)
    private BigDecimal unitValue;

    @Column(name = "impostos_rateados", precision = 15, scale = 4)
    private BigDecimal apportionedTaxes;

    @Column(name = "data_hora")
    private LocalDateTime dateTime;

    // Método utilitário de negócio no próprio model
    public void applyMovement(BigDecimal currentBalance, BigDecimal quantity) {
        this.previousBalance = currentBalance;
        this.quantity = quantity;
        this.currentBalance = this.type.calculateNewBalance(currentBalance, quantity);
    }
}