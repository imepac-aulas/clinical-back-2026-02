CREATE TABLE diagnostico (
    id                UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    atendimento_id    UUID          NOT NULL,
    paciente_id       BIGINT          NOT NULL,
    medico_id         BIGINT          NOT NULL,
    data_diagnostico  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cid10             VARCHAR(10),
    descricao         TEXT,
    gravidade         VARCHAR(30),

    CONSTRAINT fk_diagnostico_atendimento
        FOREIGN KEY (atendimento_id) REFERENCES atendimento (id) ON DELETE CASCADE
);

CREATE INDEX idx_diagnostico_atendimento ON diagnostico (atendimento_id);
CREATE INDEX idx_diagnostico_paciente    ON diagnostico (paciente_id);

-- Relação "origina": um diagnóstico pode originar 0..* solicitações de exame
ALTER TABLE solicitacao_exame
    ADD COLUMN diagnostico_id UUID,
    ADD CONSTRAINT fk_solicitacao_exame_diagnostico
        FOREIGN KEY (diagnostico_id) REFERENCES diagnostico (id) ON DELETE SET NULL;

CREATE INDEX idx_solicitacao_exame_diagnostico ON solicitacao_exame (diagnostico_id);