CREATE TABLE registro_clinico (
    id                UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    atendimento_id    UUID        NOT NULL,
    autor_id          BIGINT        NOT NULL,
    registrado_em     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    queixa_principal  TEXT,
    anamnese          TEXT,
    exame_fisico      TEXT,
    avaliacao         TEXT,
    conduta           TEXT,

    CONSTRAINT fk_registro_clinico_atendimento
        FOREIGN KEY (atendimento_id) REFERENCES atendimento (id) ON DELETE CASCADE
);

CREATE INDEX idx_registro_clinico_atendimento ON registro_clinico (atendimento_id);

CREATE TABLE consumo_insumo (
    id                UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    atendimento_id    UUID           NOT NULL,
    insumo_id         BIGINT           NOT NULL,
    responsavel_id    BIGINT           NOT NULL,
    quantidade        NUMERIC(12,3)  NOT NULL,
    registrado_em     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    justificativa     TEXT,

    CONSTRAINT fk_consumo_insumo_atendimento
        FOREIGN KEY (atendimento_id) REFERENCES atendimento (id) ON DELETE CASCADE,
    CONSTRAINT ck_consumo_insumo_quantidade CHECK (quantidade > 0)
);

CREATE INDEX idx_consumo_insumo_atendimento ON consumo_insumo (atendimento_id);
