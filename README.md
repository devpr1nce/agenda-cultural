# Agenda Cultural da Cidade

[![CI](https://github.com/devpr1nce/agenda-cultural/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/devpr1nce/agenda-cultural/actions/workflows/ci.yml)

Aplicação web em que bares, teatros e casas de show publicam seus eventos e o público descobre o que fazer na cidade. A ideia nasceu em Maceió, a partir de um uso real: reunir em um só lugar a programação dos empreendimentos locais.

É um projeto de portfólio com foco em **back-end Java**, em desenvolvimento e ainda sem versão publicada online.

**Stack:** Java 21 · Spring Boot 3.5 · Spring Security · Spring Data JPA · PostgreSQL 16 · Flyway · React · TypeScript · Thymeleaf · JUnit 5 · Testcontainers · Docker · GitHub Actions

## O que já funciona

- **Agenda pública** com paginação, busca por texto e filtros por data, categoria, bairro e preço. Buscar "forro" encontra "Forró".
- **Área do organizador** para cadastrar locais e criar, editar, publicar e cancelar eventos.
- **Eventos recorrentes:** séries semanais ou quinzenais, em que cancelar ou remarcar uma data não afeta as outras.
- **Bairros oficiais:** os 49 de Maceió, pelo Censo 2022 do IBGE, e um importador para trazer os de outras cidades.
- **Encerramento automático:** de hora em hora, uma rotina encerra os eventos que já terminaram.
- **Administração:** quem quer divulgar eventos envia um pedido, e o admin aprova ou recusa. O admin também desativa contas.
- **Cadastro e login** com senha protegida por BCrypt e três papéis: usuário, organizador e administrador.

## O que vale olhar no código

| Tema | Como foi resolvido | Onde ver |
| --- | --- | --- |
| Regras de negócio | A própria entidade valida período, preço e mudanças de status. O banco repete as regras de período e preço com constraints. | [`Evento.java`](src/main/java/br/com/agendacultural/evento/Evento.java), [`V4__criar_evento.sql`](src/main/resources/db/migration/V4__criar_evento.sql) |
| Autorização em duas camadas | A rota exige o papel de organizador, e o service confere se o registro pertence a quem está logado. | [`SecurityConfig.java`](src/main/java/br/com/agendacultural/config/SecurityConfig.java), [`LocalService.java`](src/main/java/br/com/agendacultural/local/LocalService.java) |
| Filtros combináveis | Cada filtro é uma `Specification` pequena, e a consulta usa só as que foram preenchidas. | [`EventoSpecs.java`](src/main/java/br/com/agendacultural/evento/EventoSpecs.java) |
| Consultas sem N+1 | `@EntityGraph` traz local, bairro e categoria na mesma consulta da agenda. | [`EventoRepository.java`](src/main/java/br/com/agendacultural/evento/EventoRepository.java) |
| Eventos recorrentes | A série guarda o evento base, e cada data é um evento próprio. A data prevista fica separada do início real, então remarcar não duplica a ocorrência. | [Decisão](docs/decisoes/eventos-recorrentes.md), [`SerieEvento.java`](src/main/java/br/com/agendacultural/evento/SerieEvento.java), [`SerieService.java`](src/main/java/br/com/agendacultural/evento/SerieService.java) |
| Rotina agendada | Um `@Scheduled` chama o service, que encerra tudo em um único `UPDATE`. Rodar de novo não causa efeito extra. | [`EncerramentoJob.java`](src/main/java/br/com/agendacultural/evento/EncerramentoJob.java), [`EventoRepository.java`](src/main/java/br/com/agendacultural/evento/EventoRepository.java) |
| Proteção de contas | Tentativas de login são contadas antes de conferir a senha, por conta e por endereço. A cada página, a sessão é comparada com o banco. | [`LimiteTentativas.java`](src/main/java/br/com/agendacultural/usuario/LimiteTentativas.java), [`ContaAtualizadaFilter.java`](src/main/java/br/com/agendacultural/usuario/ContaAtualizadaFilter.java) |
| Entradas inválidas | O que a tela nunca enviaria, mas a URL aceita, recebe aviso no formulário ou erro 400, e não erro 500. Os testes fazem esses pedidos à aplicação inteira. | [`SegurancaIntegrationTest.java`](src/test/java/br/com/agendacultural/integracao/SegurancaIntegrationTest.java), [`MaxBytes.java`](src/main/java/br/com/agendacultural/usuario/MaxBytes.java) |
| Backup testado | Um script perde dados de propósito e recupera pelo backup a cada push. Restaurar não apaga o banco atual. | [`testar-backup.sh`](scripts/testar-backup.sh), [`restaurar.sh`](scripts/restaurar.sh) |
| Testes com banco real | 211 testes automáticos no servidor, 113 deles de integração com um PostgreSQL em container. Todos rodam no GitHub Actions. | [`src/test`](src/test/java/br/com/agendacultural) |

## Ciclo de um evento

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Rascunho: criar
    Rascunho --> Publicado: publicar
    Rascunho --> [*]: excluir
    Publicado --> Cancelado: cancelar
    Publicado --> Encerrado: automático, após o fim
```

Um evento cancelado continua visível, com aviso, para quem já pretendia ir. Um evento encerrado sai da agenda, mas o link dele continua abrindo. Um rascunho nunca foi público, por isso pode ser excluído de verdade.

## Como rodar

Com o Docker instalado e aberto:

```bash
git clone https://github.com/devpr1nce/agenda-cultural.git
cd agenda-cultural
docker compose up --build
```

Acesse http://localhost:8080. A agenda já abre com locais e eventos **fictícios**. A [documentação técnica](docs/documentacao-tecnica.md) traz os usuários de demonstração e o passo a passo para publicar um evento.

## Próximos passos

- [x] Encerramento automático de eventos passados
- [x] Eventos recorrentes
- [x] Bairros de Maceió e importador do IBGE
- [x] Primeira revisão de segurança do código
- [x] Configuração de segurança do ambiente de produção
- [x] Limite de tentativas de login e fim da sessão de contas desativadas
- [x] Aprovação de organizadores e gestão de contas pelo admin
- [x] Backup automático do banco, com restauração testada
- [x] API REST pública de eventos e locais
- [x] Base das telas em React e design system
- [x] Páginas públicas em React, com carrossel de destaques
- [x] Prévia com imagem ao compartilhar um evento
- [x] Login, cadastro e pedido de organizador em React
- [x] Locais do organizador em React
- [ ] Eventos do organizador e administração em React
- [ ] Deploy público

## Documentação

A [documentação técnica](docs/documentacao-tecnica.md) reúne execução pela IDE, configuração, testes, estrutura de pacotes, decisões de arquitetura com vantagens e custos, e o roadmap completo.

## Autor

Desenvolvido por Luiz ([@devpr1nce](https://github.com/devpr1nce)), com apoio de IA (Claude).
