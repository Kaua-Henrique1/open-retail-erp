CREATE TABLE registro_idempotencia
(
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    chave_idempotencia VARCHAR(36) NOT NULL UNIQUE,
    data_criacao       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);
