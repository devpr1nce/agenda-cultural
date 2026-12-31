-- Nenhuma versão anterior gravava nesta tabela, então as colunas NOT NULL não precisam de valor padrão.
ALTER TABLE solicitacao_organizador ADD COLUMN estabelecimento VARCHAR(120) NOT NULL;
-- Site, Instagram ou telefone: é por onde o admin confere se o pedido é verdadeiro.
ALTER TABLE solicitacao_organizador ADD COLUMN contato VARCHAR(200) NOT NULL;
ALTER TABLE solicitacao_organizador ADD COLUMN analisado_em TIMESTAMPTZ;

-- Um pedido em análise por pessoa, mesmo com dois cliques ao mesmo tempo.
CREATE UNIQUE INDEX uk_solicitacao_pendente ON solicitacao_organizador (usuario_id) WHERE status = 'PENDENTE';
CREATE INDEX idx_solicitacao_status ON solicitacao_organizador (status, criado_em);
