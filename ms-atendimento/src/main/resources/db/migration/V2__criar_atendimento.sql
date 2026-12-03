CREATE TABLE atendimento (
    id                    UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    prontuario_id         UUID          NOT NULL,
    paciente_id           BIGINT          NOT NULL,
    item_agendamento_id   BIGINT,
    medico_id             BIGINT          NOT NULL,
    procedimento_id       BIGINT,
    tipo                  VARCHAR(30)   NOT NULL,
    inicio                TIMESTAMP     NOT NULL,
    fim                   TIMESTAMP,
    status                VARCHAR(30)   NOT NULL,
    queixa_principal      TEXT,
    observacoes           TEXT,

    CONSTRAINT fk_atendimento_prontuario
        FOREIGN KEY (prontuario_id) REFERENCES prontuario (id)
);

CREATE INDEX idx_atendimento_prontuario ON atendimento (prontuario_id);
CREATE INDEX idx_atendimento_paciente   ON atendimento (paciente_id);
CREATE INDEX idx_atendimento_medico     ON atendimento (medico_id);
