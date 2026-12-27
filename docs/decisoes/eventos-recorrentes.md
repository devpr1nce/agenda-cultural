# Eventos recorrentes: série e uma linha por data

Aprovado por Luiz em 27/12/2026.

## Problema

"Toda quinta, 20h" precisa aparecer na agenda, e o organizador precisa poder **cancelar ou remarcar uma data** sem apagar a série. A ideia de separar a ocorrência do evento base veio de um desenvolvedor, em um comentário no LinkedIn.

## Caminhos considerados

| Caminho | Vantagem | Custo |
| --- | --- | --- |
| **Série + um `evento` por data (escolhido)** | Agenda, filtros, link próprio e encerramento funcionam sem mudança. | Título e descrição se repetem em cada data. Mudar todas exige editar uma a uma. |
| Todo evento vira base + ocorrências, em tabelas separadas | Nenhum dado repetido. | Refaz consultas, telas e ciclo de status, até para evento de um dia só. |

## Como funciona

- `serie_evento` guarda a repetição e o **evento base**: título, local, preço e o que mais for comum às datas.
- Cada data é um `evento` com `serie_id` e `data_prevista`. A data prevista nunca muda, mesmo que o evento seja remarcado, e é única dentro da série.
- `proxima_data` diz de onde a geração continua. Por isso uma data remarcada ou um rascunho excluído não volta.
- São geradas as datas das próximas 8 semanas, ou das 8 primeiras se a série começar no futuro. Uma rotina completa as seguintes até a data limite.
- A linha da série é bloqueada (`SELECT ... FOR UPDATE`) durante a geração. Duas instâncias não geram a mesma data.

## Regras

1. A repetição é semanal ou quinzenal. A primeira data precisa ser futura, e a data limite precisa incluir ao menos uma repetição.
2. A série nasce como rascunho. Publicar vale para todas as datas futuras, e as geradas depois já nascem publicadas.
3. Cancelar ou editar uma data não altera as outras.
4. Mudar o início de uma data já publicada mostra "Remarcado" e o horário original na página do evento.
5. Encerrar a série cancela as datas futuras publicadas, apaga os rascunhos e para a geração. Uma data em andamento segue até o fim.
6. Uma série em rascunho pode ser excluída, porque nunca foi pública.
7. Com o local desativado, a geração fica parada. Ao reativar, ela continua e pula as datas que passaram.

## Fora desta versão

- Editar todas as datas de uma vez.
- Repetição mensal: "quinta, mensal" não diz se é a 1ª ou a 3ª quinta.
