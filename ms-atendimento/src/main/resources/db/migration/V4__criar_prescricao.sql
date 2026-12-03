CREATE TABLE prescricao (
    id               UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    atendimento_id   UUID        NOT NULL,
    emitida_em       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    orientacoes      TEXT,

    CONSTRAINT fk_prescricao_atendimento
        FOREIGN KEY (atendimento_id) REFERENCES atendimento (id) ON DELETE CASCADE
);

CREATE INDEX idx_prescricao_atendimento ON prescricao (atendimento_id);

CREATE TABLE item_prescricao (
    id                UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    prescricao_id     UUID           NOT NULL,
    medicamento       VARCHAR(255)   NOT NULL,
    dosagem           VARCHAR(100)   NOT NULL,
    frequencia        VARCHAR(100)   NOT NULL,
    duracao           VARCHAR(100),
    via_administracao VARCHAR(50),

    CONSTRAINT fk_item_prescricao_prescricao
        FOREIGN KEY (prescricao_id) REFERENCES prescricao (id) ON DELETE CASCADE
);

CREATE INDEX idx_item_prescricao_prescricao ON item_prescricao (prescricao_id);
