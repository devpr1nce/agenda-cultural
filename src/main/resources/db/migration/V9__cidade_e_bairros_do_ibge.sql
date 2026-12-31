-- Bairros passam a pertencer a uma cidade, o que prepara a expansão para além de Maceió.
CREATE TABLE cidade (
    id          BIGSERIAL    PRIMARY KEY,
    codigo_ibge INTEGER      NOT NULL,
    nome        VARCHAR(100) NOT NULL,
    uf          VARCHAR(2)   NOT NULL,
    CONSTRAINT uk_cidade_codigo_ibge UNIQUE (codigo_ibge)
);

INSERT INTO cidade (codigo_ibge, nome, uf) VALUES (2704302, 'Maceió', 'AL');

ALTER TABLE bairro ADD COLUMN cidade_id BIGINT REFERENCES cidade (id);
ALTER TABLE bairro ADD COLUMN codigo_ibge BIGINT;
UPDATE bairro SET cidade_id = (SELECT id FROM cidade WHERE codigo_ibge = 2704302);
ALTER TABLE bairro ALTER COLUMN cidade_id SET NOT NULL;

-- Os 49 bairros do Censo 2022 (IBGE, tabela 9923 do SIDRA).
-- Quem já existia só ganha o código: o id não muda e os locais continuam ligados ao bairro.
INSERT INTO bairro (cidade_id, codigo_ibge, nome)
SELECT c.id, b.codigo, b.nome
  FROM cidade c,
       (VALUES
        (2704302001, 'Antares'),
        (2704302002, 'Barro Duro'),
        (2704302003, 'Bebedouro'),
        (2704302004, 'Benedito Bentes'),
        (2704302005, 'Bom Parto'),
        (2704302006, 'Canaã'),
        (2704302007, 'Centro'),
        (2704302008, 'Chã de Bebedouro'),
        (2704302009, 'Chã da Jaqueira'),
        (2704302010, 'Cidade Universitária'),
        (2704302011, 'Clima Bom'),
        (2704302012, 'Cruz das Almas'),
        (2704302013, 'Farol'),
        (2704302014, 'Feitosa'),
        (2704302015, 'Fernão Velho'),
        (2704302016, 'Garça Torta'),
        (2704302017, 'Gruta de Lourdes'),
        (2704302018, 'Guaxuma'),
        (2704302019, 'Ipioca'),
        (2704302020, 'Jacarecica'),
        (2704302021, 'Jacintinho'),
        (2704302022, 'Jaraguá'),
        (2704302023, 'Jardim Petrópolis'),
        (2704302024, 'Jatiúca'),
        (2704302025, 'Levada'),
        (2704302026, 'Mangabeiras'),
        (2704302028, 'Ouro Preto'),
        (2704302029, 'Pajuçara'),
        (2704302030, 'Pescaria'),
        (2704302031, 'Petrópolis'),
        (2704302032, 'Pinheiro'),
        (2704302033, 'Pitanguinha'),
        (2704302034, 'Poço'),
        (2704302035, 'Ponta da Terra'),
        (2704302036, 'Ponta Grossa'),
        (2704302037, 'Pontal da Barra'),
        (2704302038, 'Ponta Verde'),
        (2704302039, 'Prado'),
        (2704302040, 'Riacho Doce'),
        (2704302041, 'Rio Novo'),
        (2704302042, 'Santa Amélia'),
        (2704302043, 'Santa Lúcia'),
        (2704302044, 'Santo Amaro'),
        (2704302045, 'Santos Dumont'),
        (2704302046, 'São Jorge'),
        (2704302047, 'Serraria'),
        (2704302048, 'Tabuleiro do Martins'),
        (2704302049, 'Trapiche da Barra'),
        (2704302050, 'Vergel do Lago')
       ) AS b (codigo, nome)
 WHERE c.codigo_ibge = 2704302
ON CONFLICT (nome) DO UPDATE SET codigo_ibge = EXCLUDED.codigo_ibge;

-- O nome deixa de ser único: quase toda cidade tem um Centro, e algumas têm dois bairros
-- de mesmo nome. Quem identifica o bairro é o código do IBGE.
ALTER TABLE bairro DROP CONSTRAINT uk_bairro_nome;
ALTER TABLE bairro ADD CONSTRAINT uk_bairro_codigo_ibge UNIQUE (codigo_ibge);
CREATE INDEX idx_bairro_cidade ON bairro (cidade_id);
