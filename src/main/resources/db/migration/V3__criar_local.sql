CREATE TABLE local (
    id              BIGSERIAL     PRIMARY KEY,
    nome            VARCHAR(120)  NOT NULL,
    slug            VARCHAR(140)  NOT NULL,
    descricao       TEXT,
    endereco        VARCHAR(200)  NOT NULL,
    bairro_id       BIGINT        NOT NULL REFERENCES bairro (id),
    latitude        NUMERIC(9, 6),
    longitude       NUMERIC(9, 6),
    telefone        VARCHAR(20),
    instagram       VARCHAR(80),
    site            VARCHAR(200),
    organizador_id  BIGINT        NOT NULL REFERENCES usuario (id),
    ativo           BOOLEAN       NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_local_slug UNIQUE (slug)
);

CREATE INDEX idx_local_bairro ON local (bairro_id);
CREATE INDEX idx_local_organizador ON local (organizador_id);

CREATE TABLE midia_local (
    id       BIGSERIAL    PRIMARY KEY,
    local_id BIGINT       NOT NULL REFERENCES local (id),
    url      VARCHAR(300) NOT NULL,
    ordem    INT          NOT NULL DEFAULT 0
);
