# Agenda Cultural da Cidade

Plataforma onde bares, pubs, restaurantes e casas de show publicam seus eventos e o público descobre o que fazer na cidade, com filtros por data, categoria, bairro e preço.

Projeto de portfólio em **Java 21 + Spring Boot 3**, com telas renderizadas no servidor via **Thymeleaf**.

## Stack

| Camada | Tecnologia |
| --- | --- |
| Linguagem | Java 21 |
| Framework | Spring Boot 3.5 (Web, Validation, Data JPA) |
| Telas | Thymeleaf + CSS próprio |
| Segurança | Spring Security com login por sessão e CSRF |
| Banco | PostgreSQL 16 |
| Migrations | Flyway |
| Testes | JUnit 5, Mockito, Testcontainers |
| Infra | Docker, docker-compose, GitHub Actions |

## Como rodar

### Com Docker (mais simples)

```bash
docker compose up --build
```

Acesse http://localhost:8080.

### Pela IDE ou terminal

Suba só o banco e rode a aplicação com o Maven Wrapper:

```bash
docker compose up -d db
./mvnw spring-boot:run
```

### Usuários de demonstração (perfil `dev`)

| E-mail | Senha | Papel |
| --- | --- | --- |
| admin@agenda.local | senha123 | ADMIN |
| organizador@agenda.local | senha123 | ORGANIZADOR |

Eles são criados ao iniciar no perfil `dev`. Em produção, desative esse perfil.

O perfil `dev` também cria locais e eventos **fictícios**, com datas calculadas a partir de hoje. Eventos que já passaram ganham uma nova data ao reiniciar a aplicação. Para começar com a agenda vazia, use `app.dev.criar-eventos-demo: false`.

Para trocar o título da página inicial, ajuste `app.onde` em `application.yml` (ex.: `em Olinda`). Os bairros são os de Maceió, definidos na migration `V7`.

As ilustrações em `static/img` foram feitas para este projeto. As fontes em `static/fonts` usam a licença SIL OFL 1.1.

## Testes

```bash
./mvnw verify
```

Os testes de integração usam Testcontainers e precisam de Docker. Sem Docker, eles são pulados e só os testes unitários rodam.

## Estrutura

```text
br.com.agendacultural
├── config/      segurança, fuso horário, relógio, dados de demonstração
├── shared/      exceções e utilitários (slug)
├── usuario/     cadastro, login e usuário logado
├── catalogo/    bairros e categorias
├── local/       CRUD de locais (público + área do organizador)
└── evento/      CRUD de eventos, filtros da agenda e ciclo de status
```

## Decisões de arquitetura

- **Organização por domínio:** cada pacote reúne entidade, repositório, service e controller do seu assunto.
- **Datas em UTC:** o banco guarda `timestamptz` e a conversão para `America/Sao_Paulo` acontece só na tela.
- **Regras na entidade:** `Evento` valida período, preço e transições de status, então nenhum caminho cria um evento inválido.
- **Regra de posse:** além da rota exigir o papel ORGANIZADOR, o service confere se o local ou evento pertence ao usuário logado.
- **Exclusão lógica:** locais são desativados e eventos cancelados, preservando histórico e favoritos.
- **Filtros dinâmicos:** `Specification` do Spring Data, uma por filtro, combinadas só quando usadas.
- **Sem N+1:** `@EntityGraph` carrega local, bairro e categoria na mesma consulta da listagem.

## Roadmap

- [x] Esqueleto, migrations do MVP, login por sessão
- [x] CRUD de locais e eventos, agenda com filtros e paginação
- [ ] Eventos recorrentes (geração das ocorrências)
- [ ] Job que encerra eventos passados
- [ ] Favoritos e seguir locais
- [ ] Solicitação de perfil organizador e moderação pelo admin
- [ ] Deploy público
