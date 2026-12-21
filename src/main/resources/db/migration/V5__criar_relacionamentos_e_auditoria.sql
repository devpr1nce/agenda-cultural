-- Chave composta: impossível favoritar o mesmo evento duas vezes.
CREATE TABLE favorito (
    usuario_id BIGINT      NOT NULL REFERENCES usuario (id),
    evento_id  BIGINT      NOT NULL REFERENCES evento (id),
    criado_em  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (usuario_id, evento_id)
);

CREATE TABLE seguidor_local (
    usuario_id BIGINT      NOT NULL REFERENCES usuario (id),
    local_id   BIGINT      NOT NULL REFERENCES local (id),
    criado_em  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (usuario_id, local_id)
);

-- Só quem fez o quê e quando. Nada de senha ou dado pessoal aqui.
CREATE TABLE auditoria (
    id          BIGSERIAL   PRIMARY KEY,
    usuario_id  BIGINT      REFERENCES usuario (id),
    acao        VARCHAR(40) NOT NULL,
    entidade    VARCHAR(40) NOT NULL,
    entidade_id BIGINT,
    criado_em   TIMESTAMPTZ NOT NULL DEFAULT now()
);
