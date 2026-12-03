CREATE TABLE prontuario (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    paciente_id             BIGINT        NOT NULL,
    criado_em               TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    alergias                TEXT,
    medicamentos_em_uso     TEXT,
    doencas_pre_existentes  TEXT,
    historico_familiar      TEXT,

    CONSTRAINT uk_prontuario_paciente UNIQUE (paciente_id)
);
