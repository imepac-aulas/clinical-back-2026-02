CREATE TABLE solicitacao_exame (
    id                UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    atendimento_id    UUID        NOT NULL,
    solicitada_em     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    indicacao_clinica TEXT,

    CONSTRAINT fk_solicitacao_exame_atendimento
        FOREIGN KEY (atendimento_id) REFERENCES atendimento (id) ON DELETE CASCADE
);

CREATE INDEX idx_solicitacao_exame_atendimento ON solicitacao_exame (atendimento_id);

CREATE TABLE item_solicitacao_exame (
    id                    UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    solicitacao_exame_id  UUID           NOT NULL,
    procedimento_id       BIGINT           NOT NULL,
    descricao_exame       VARCHAR(255),

    CONSTRAINT fk_item_solicitacao_exame_solicitacao
        FOREIGN KEY (solicitacao_exame_id) REFERENCES solicitacao_exame (id) ON DELETE CASCADE
);

CREATE INDEX idx_item_solicitacao_exame_solicitacao ON item_solicitacao_exame (solicitacao_exame_id);
