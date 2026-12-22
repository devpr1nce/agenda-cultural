-- Usuários do sistema. O "visitante" não é gravado: visitante é quem não tem conta.
CREATE TABLE usuario (
    id          BIGSERIAL    PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    email       VARCHAR(160) NOT NULL,
    senha_hash  VARCHAR(100) NOT NULL,
    papel       VARCHAR(20)  NOT NULL DEFAULT 'USUARIO',
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT ck_usuario_papel CHECK (papel IN ('USUARIO', 'ORGANIZADOR', 'ADMIN'))
);

CREATE TABLE solicitacao_organizador (
    id              BIGSERIAL   PRIMARY KEY,
    usuario_id      BIGINT      NOT NULL REFERENCES usuario (id),
    mensagem        TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    motivo_rejeicao TEXT,
    analisado_por   BIGINT      REFERENCES usuario (id),
    criado_em       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_solicitacao_status CHECK (status IN ('PENDENTE', 'APROVADA', 'REJEITADA'))
);
