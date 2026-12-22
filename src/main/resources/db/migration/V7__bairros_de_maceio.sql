-- Troca as zonas genéricas da V2 por bairros de Maceió.
-- UPDATE (e não DELETE) mantém os ids, então os locais já cadastrados continuam ligados a um bairro.
UPDATE bairro SET nome = 'Jatiúca'  WHERE nome = 'Zona Norte';
UPDATE bairro SET nome = 'Pajuçara' WHERE nome = 'Zona Sul';
UPDATE bairro SET nome = 'Jaraguá'  WHERE nome = 'Zona Leste';
UPDATE bairro SET nome = 'Farol'    WHERE nome = 'Zona Oeste';

INSERT INTO bairro (nome) VALUES
    ('Ponta Verde'), ('Pontal da Barra'), ('Cruz das Almas'), ('Mangabeiras'),
    ('Poço'), ('Benedito Bentes'), ('Tabuleiro do Martins')
ON CONFLICT (nome) DO NOTHING;
