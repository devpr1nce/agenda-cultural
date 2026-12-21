CREATE TABLE bairro (
    id   BIGSERIAL   PRIMARY KEY,
    nome VARCHAR(80) NOT NULL,
    CONSTRAINT uk_bairro_nome UNIQUE (nome)
);

CREATE TABLE categoria (
    id   BIGSERIAL   PRIMARY KEY,
    nome VARCHAR(60) NOT NULL,
    slug VARCHAR(80) NOT NULL,
    CONSTRAINT uk_categoria_nome UNIQUE (nome),
    CONSTRAINT uk_categoria_slug UNIQUE (slug)
);

-- Dados de referência. Troque os bairros pelos da sua cidade numa nova migration.
INSERT INTO bairro (nome) VALUES
    ('Centro'), ('Zona Norte'), ('Zona Sul'), ('Zona Leste'), ('Zona Oeste');

INSERT INTO categoria (nome, slug) VALUES
    ('Música ao vivo', 'musica-ao-vivo'),
    ('Teatro', 'teatro'),
    ('Stand-up', 'stand-up'),
    ('Festa', 'festa'),
    ('Exposição', 'exposicao'),
    ('Gastronomia', 'gastronomia');
