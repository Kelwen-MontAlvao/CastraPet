-- cpf e telefone são gravados cifrados (AES-256-GCM) pela aplicação.
-- cpf_hash (HMAC-SHA256) existe apenas para garantir unicidade sem expor o CPF.
CREATE TABLE usuarios (
    id          BIGSERIAL PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    cpf         VARCHAR(120),
    cpf_hash    VARCHAR(64) UNIQUE,
    telefone    VARCHAR(120),
    email       VARCHAR(160) NOT NULL UNIQUE,
    senha_hash  VARCHAR(100) NOT NULL,
    perfil      VARCHAR(20)  NOT NULL,
    crmv        VARCHAR(20),
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('TUTOR', 'VETERINARIO', 'ADMIN'))
);

CREATE TABLE pets (
    id               BIGSERIAL PRIMARY KEY,
    tutor_id         BIGINT       NOT NULL REFERENCES usuarios (id),
    nome             VARCHAR(80)  NOT NULL,
    especie          VARCHAR(10)  NOT NULL,
    porte            VARCHAR(10)  NOT NULL,
    sexo             VARCHAR(10)  NOT NULL,
    idade            VARCHAR(40)  NOT NULL,
    peso_kg          NUMERIC(5,2) NOT NULL,
    vacinacao_em_dia BOOLEAN      NOT NULL,
    observacoes      VARCHAR(500),
    criado_em        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_pets_especie CHECK (especie IN ('GATO', 'CAO')),
    CONSTRAINT ck_pets_porte CHECK (porte IN ('PEQUENO', 'MEDIO', 'GRANDE')),
    CONSTRAINT ck_pets_sexo CHECK (sexo IN ('MACHO', 'FEMEA')),
    CONSTRAINT ck_pets_peso CHECK (peso_kg > 0)
);
CREATE INDEX idx_pets_tutor ON pets (tutor_id);

CREATE TABLE agendamentos (
    id                BIGSERIAL PRIMARY KEY,
    pet_id            BIGINT      NOT NULL REFERENCES pets (id),
    data_agendamento  DATE        NOT NULL,
    status            VARCHAR(20) NOT NULL,
    veterinario_id    BIGINT REFERENCES usuarios (id),
    versao            BIGINT      NOT NULL DEFAULT 0,
    criado_em         TIMESTAMPTZ NOT NULL DEFAULT now(),
    atualizado_em     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_agendamentos_status CHECK (status IN ('AGENDADO', 'EM_ATENDIMENTO', 'CONCLUIDO', 'CANCELADO', 'NAO_APTO'))
);
CREATE INDEX idx_agendamentos_pet ON agendamentos (pet_id);
CREATE INDEX idx_agendamentos_data_status ON agendamentos (data_agendamento, status);

CREATE TABLE atendimentos (
    id                          BIGSERIAL PRIMARY KEY,
    agendamento_id              BIGINT       NOT NULL UNIQUE REFERENCES agendamentos (id),
    veterinario_id              BIGINT       NOT NULL REFERENCES usuarios (id),
    peso_kg                     NUMERIC(5,2) NOT NULL,
    apto_para_cirurgia          BOOLEAN      NOT NULL,
    anestesia                   VARCHAR(200),
    medicacao                   VARCHAR(500),
    intercorrencias             VARCHAR(1000),
    orientacoes_pos_operatorio  VARCHAR(1000),
    observacoes                 VARCHAR(1000),
    realizado_em                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_atendimentos_peso CHECK (peso_kg > 0)
);
