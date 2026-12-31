# Bairros pelo IBGE

**Objetivo:** ter todos os bairros de Maceió e poder trazer os de outras cidades sem digitar listas.

**Fora do escopo:** filtro de cidade nas telas, fuso por cidade e cidades sem bairros no IBGE (ex.: São Paulo e Brasília).

## Abordagens
- **A. Só migration:** simples, mas cada cidade exige trabalho manual.
- **B. Migration + importador (escolhida):** Maceió já vem pronta, e novas cidades entram pelo código IBGE.
- **C. Consulta ao vivo:** o site dependeria do IBGE para dados que quase não mudam.

## Desenho
- Nova tabela `cidade`. Todo bairro pertence a uma cidade e guarda o código IBGE.
- O código IBGE identifica o bairro. O nome não serve: há cidades com dois bairros de mesmo nome (ex.: Centro, em Ipojuca).
- A migration `V9` grava os 49 bairros de Maceió e mantém os ids dos 12 que já existiam.
- `IBGE_IMPORTAR=2611606,2800308` importa essas cidades ao iniciar. Repetir não duplica, e nada é apagado.
- Se o IBGE falhar, o erro vai para o log e a aplicação sobe normalmente.
- As telas mostram só os bairros da cidade em `app.cidade-ibge`, até existir o filtro por cidade.

**Fonte:** Censo 2022, tabela 9923 do SIDRA (API pública, sem chave).
