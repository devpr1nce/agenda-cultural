-- Nenhuma versão anterior gravava em serie_evento, então as colunas NOT NULL não precisam de valor padrão.

-- A primeira data já define o dia da semana e qual semana vale na quinzenal.
ALTER TABLE serie_evento DROP COLUMN dia_da_semana;
ALTER TABLE serie_evento ADD COLUMN primeira_data DATE NOT NULL;
-- De onde a geração continua. Só avança: data remarcada ou excluída não é gerada de novo.
ALTER TABLE serie_evento ADD COLUMN proxima_data DATE NOT NULL;
ALTER TABLE serie_evento ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'RASCUNHO';

-- Evento base: o que cada nova data copia.
ALTER TABLE serie_evento ADD COLUMN titulo VARCHAR(150) NOT NULL;
ALTER TABLE serie_evento ADD COLUMN descricao TEXT;
ALTER TABLE serie_evento ADD COLUMN local_id BIGINT NOT NULL REFERENCES local (id);
ALTER TABLE serie_evento ADD COLUMN categoria_id BIGINT NOT NULL REFERENCES categoria (id);
ALTER TABLE serie_evento ADD COLUMN gratuito BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE serie_evento ADD COLUMN preco_minimo NUMERIC(10, 2);
ALTER TABLE serie_evento ADD COLUMN classificacao_etaria VARCHAR(10) NOT NULL DEFAULT 'LIVRE';
ALTER TABLE serie_evento ADD COLUMN imagem_capa_url VARCHAR(300);
ALTER TABLE serie_evento ADD COLUMN criado_por BIGINT NOT NULL REFERENCES usuario (id);
ALTER TABLE serie_evento ADD COLUMN criado_em TIMESTAMPTZ NOT NULL DEFAULT now();

-- Mensal fica para depois: falta definir se é a 1ª, a 2ª ou a última quinta do mês.
ALTER TABLE serie_evento DROP CONSTRAINT ck_serie_frequencia;
ALTER TABLE serie_evento ADD CONSTRAINT ck_serie_frequencia CHECK (frequencia IN ('SEMANAL', 'QUINZENAL'));
ALTER TABLE serie_evento ADD CONSTRAINT ck_serie_status CHECK (status IN ('RASCUNHO', 'PUBLICADA', 'ENCERRADA'));
ALTER TABLE serie_evento ADD CONSTRAINT ck_serie_limite CHECK (data_limite > primeira_data);

CREATE INDEX idx_serie_local ON serie_evento (local_id);

-- A data que a série previa. Não muda quando o evento é remarcado.
ALTER TABLE evento ADD COLUMN data_prevista DATE;
-- Início que o público conhecia antes da remarcação.
ALTER TABLE evento ADD COLUMN remarcado_de TIMESTAMPTZ;
ALTER TABLE evento ADD CONSTRAINT ck_evento_serie CHECK ((serie_id IS NULL) = (data_prevista IS NULL));
-- Última linha de defesa contra gerar a mesma data duas vezes.
ALTER TABLE evento ADD CONSTRAINT uk_evento_serie_data UNIQUE (serie_id, data_prevista);
