CREATE TABLE IF NOT EXISTS atendimento.sessao_revogada (
    jti       VARCHAR(64)  NOT NULL PRIMARY KEY,
    expira_em TIMESTAMPTZ  NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sessao_revogada_expira_em
    ON atendimento.sessao_revogada (expira_em);

CREATE TABLE IF NOT EXISTS atendimento.sessao_corte_profissional (
    profissional_id    UUID        NOT NULL PRIMARY KEY,
    invalidar_antes_de TIMESTAMPTZ NOT NULL
);
