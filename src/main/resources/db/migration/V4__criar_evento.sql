-- Padrão de repetição ("toda quinta, 20h"). As ocorrências viram linhas em evento.
CREATE TABLE serie_evento (
    id               BIGSERIAL   PRIMARY KEY,
    frequencia       VARCHAR(20) NOT NULL,
    dia_da_semana    VARCHAR(10) NOT NULL,
    hora_inicio      TIME        NOT NULL,
    duracao_minutos  INT         NOT NULL,
    data_limite      DATE        NOT NULL,
    CONSTRAINT ck_serie_frequencia CHECK (frequencia IN ('SEMANAL', 'QUINZENAL', 'MENSAL')),
    CONSTRAINT ck_serie_duracao CHECK (duracao_minutos > 0)
);

CREATE TABLE evento (
    id                   BIGSERIAL     PRIMARY KEY,
    titulo               VARCHAR(150)  NOT NULL,
    slug                 VARCHAR(180)  NOT NULL,
    descricao            TEXT,
    local_id             BIGINT        NOT NULL REFERENCES local (id),
    categoria_id         BIGINT        NOT NULL REFERENCES categoria (id),
    serie_id             BIGINT        REFERENCES serie_evento (id),
    inicio               TIMESTAMPTZ   NOT NULL,
    fim                  TIMESTAMPTZ   NOT NULL,
    gratuito             BOOLEAN       NOT NULL DEFAULT FALSE,
    preco_minimo         NUMERIC(10, 2),
    classificacao_etaria VARCHAR(10)   NOT NULL DEFAULT 'LIVRE',
    imagem_capa_url      VARCHAR(300),
    status               VARCHAR(20)   NOT NULL DEFAULT 'RASCUNHO',
    criado_por           BIGINT        NOT NULL REFERENCES usuario (id),
    criado_em            TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_evento_slug UNIQUE (slug),
    -- As regras de negócio também ficam no banco: é a última linha de defesa.
    CONSTRAINT ck_evento_periodo CHECK (fim > inicio),
    CONSTRAINT ck_evento_preco CHECK (NOT gratuito OR COALESCE(preco_minimo, 0) = 0),
    CONSTRAINT ck_evento_preco_positivo CHECK (preco_minimo IS NULL OR preco_minimo >= 0),
    CONSTRAINT ck_evento_status CHECK (status IN ('RASCUNHO', 'PUBLICADO', 'CANCELADO', 'ENCERRADO')),
    CONSTRAINT ck_evento_classificacao CHECK (classificacao_etaria IN ('LIVRE', 'DEZ', 'DOZE', 'CATORZE', 'DEZESSEIS', 'DEZOITO'))
);

-- A agenda por período é a consulta mais executada.
CREATE INDEX idx_evento_inicio ON evento (inicio);
CREATE INDEX idx_evento_status_inicio ON evento (status, inicio);
CREATE INDEX idx_evento_local ON evento (local_id);
CREATE INDEX idx_evento_categoria ON evento (categoria_id);
