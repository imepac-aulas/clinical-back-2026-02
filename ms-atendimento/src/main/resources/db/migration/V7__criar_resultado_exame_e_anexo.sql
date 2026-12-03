CREATE TABLE resultado_exame (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    atendimento_id  UUID          NOT NULL,
    responsavel_id  BIGINT          NOT NULL,
    publicado_em    TIMESTAMP,
    laudo           TEXT,
    status          VARCHAR(30)   NOT NULL,

    CONSTRAINT fk_resultado_exame_atendimento
        FOREIGN KEY (atendimento_id) REFERENCES atendimento (id) ON DELETE CASCADE
);

CREATE INDEX idx_resultado_exame_atendimento ON resultado_exame (atendimento_id);

CREATE TABLE anexo_clinico (
    id                  UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    resultado_exame_id  UUID           NOT NULL,
    nome_arquivo        VARCHAR(255)   NOT NULL,
    referencia_arquivo  VARCHAR(500)   NOT NULL,
    tipo_conteudo       VARCHAR(100),

    CONSTRAINT fk_anexo_clinico_resultado_exame
        FOREIGN KEY (resultado_exame_id) REFERENCES resultado_exame (id) ON DELETE CASCADE
);

CREATE INDEX idx_anexo_clinico_resultado_exame ON anexo_clinico (resultado_exame_id);
