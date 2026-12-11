ALTER TABLE venda
    ADD COLUMN versao BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN cancelada_em TIMESTAMP,
    ADD COLUMN cancelada_por UUID REFERENCES utilizador (id),
    ADD COLUMN motivo_cancelamento TEXT;

ALTER TABLE turno_caixa
    ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;

ALTER TABLE terminal_caixa
    ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX uq_turno_aberto_utilizador
    ON turno_caixa (utilizador_id)
    WHERE status = 'ABERTO';

CREATE UNIQUE INDEX uq_turno_aberto_terminal
    ON turno_caixa (terminal_caixa_id)
    WHERE status = 'ABERTO';
