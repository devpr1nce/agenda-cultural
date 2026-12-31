# Documentação técnica

Material de consulta para rodar, testar e entender o projeto. A apresentação está no [README](../README.md).

- [Como rodar](#como-rodar)
- [Usuários de demonstração](#usuários-de-demonstração)
- [Eventos de demonstração](#eventos-de-demonstração)
- [Publicar um evento](#publicar-um-evento)
- [Configuração](#configuração)
- [Produção](#produção)
- [Testes](#testes)
- [Stack](#stack)
- [Estrutura](#estrutura)
- [Decisões de arquitetura](#decisões-de-arquitetura)
- [Roadmap](#roadmap)

## Como rodar

### Com Docker (mais simples)

Sobe o banco e a aplicação. Só precisa do Docker.

```bash
docker compose up --build
```

Acesse http://localhost:8080.

### Pela IDE ou terminal

Precisa do Java 21 e do Docker. Suba só o banco e rode a aplicação com o Maven Wrapper:

```bash
docker compose up -d db
./mvnw spring-boot:run
```

No Prompt de Comando do Windows, use `mvnw.cmd spring-boot:run`. Esse comando já usa o perfil `dev`.

Na IDE, execute a classe `AgendaCulturalApplication` com a variável de ambiente `SPRING_PROFILES_ACTIVE=dev`. Sem ela, a aplicação usa a configuração de produção e não sobe sem a conexão do banco.

### Parar e recomeçar

```bash
docker compose down      # para tudo e mantém os dados
docker compose down -v   # para tudo e apaga os dados do banco
```

## Usuários de demonstração

| E-mail | Senha | Papel |
| --- | --- | --- |
| admin@agenda.local | senha123 | ADMIN |
| organizador@agenda.local | senha123 | ORGANIZADOR |

Eles são criados ao iniciar no perfil `dev`, que o docker compose e o `./mvnw spring-boot:run` já ativam. Servem só para uso local: em produção, não ative esse perfil. Fora desses dois casos, vale a configuração de [produção](#produção), que não cria nenhum usuário.

Quem se cadastra pela tela recebe o papel USUARIO, que não dá acesso à área do organizador. Em **Quero divulgar eventos**, a pessoa envia um pedido, e um admin aprova ou recusa em **Administração**.

## Eventos de demonstração

O perfil `dev` também cria locais e eventos **fictícios**, com datas calculadas a partir de hoje. Eventos que já passaram ganham uma nova data ao reiniciar a aplicação. Para começar com a agenda vazia, use `app.dev.criar-eventos-demo: false` em `application-dev.yml`.

## Publicar um evento

Para ver o fluxo completo:

1. Entre com `organizador@agenda.local`.
2. Cadastre um local.
3. Crie um evento nesse local, com data futura. Ele nasce como rascunho.
4. Publique o evento. Ele passa a aparecer na agenda pública.

## Criar um evento recorrente

1. Em "Novo evento", preencha a primeira data, escolha "Semanal" ou "Quinzenal" em "Repetir" e informe até quando.
2. Em "Meus eventos", use "Publicar série". As datas das próximas 8 semanas entram na agenda, e uma rotina cria as seguintes.
3. Para mudar um dia só, use "Editar" ou "Cancelar" na linha daquela data. "Encerrar série" cancela todas as datas futuras.

As regras completas estão em [Eventos recorrentes](decisoes/eventos-recorrentes.md).

## API REST

As leituras públicas ficam em `/api/v1` e não exigem login:

| Rota | Devolve |
| --- | --- |
| `GET /vitrine` | Destaques e fileiras da página inicial |
| `GET /eventos` | Lista paginada, com os filtros da agenda: `periodo`, `categoriaId`, `bairroId`, `gratuito`, `precoMax`, `q` e `pagina` |
| `GET /eventos/{slug}` | Um evento |
| `GET /locais` e `GET /locais/{slug}` | Locais ativos, e um local com os próximos eventos |
| `GET /sessao` | Quem está logado: nome e papel, ou nulo para visitante |
| `GET /csrf` | Token exigido em toda escrita, e o cabeçalho em que ele vai |
| `DELETE /sessao` | Sai da conta |
| `GET /categorias` e `GET /bairros` | Opções dos filtros |
| `GET /site` | Título da página inicial e fuso das datas |

- **Documentação navegável:** no perfil `dev`, abra <http://localhost:8080/swagger-ui.html>. Fora dele, ela não existe.
- **Datas** em UTC. Mostre no fuso devolvido por `/site`, e não no do visitante.
- **Erros** no formato Problem Details (RFC 9457). O 400 traz `campos`, com o nome e o motivo de cada campo recusado.
- **Destaques:** os próximos eventos publicados com imagem, no máximo 6, com até 2 por categoria e uma data por série. Fileiras com menos de 3 eventos não aparecem.

Rotas da conta. Toda escrita exige o token de `GET /csrf`, no cabeçalho que ele informa:

- `POST /sessao` e `DELETE /sessao`: entra e sai. `GET /sessao` diz quem está logado.
- `POST /contas`: cria conta.
- `GET` e `POST /conta/solicitacao`: vê e envia o pedido de organizador. Exige login.

Rotas do organizador. Cada um só mexe no que é seu, e o admin, em tudo:

- `GET` e `POST /organizador/locais`: lista e cadastra.
- `GET` e `PUT /organizador/locais/{id}`: lê e edita.
- `POST /organizador/locais/{id}/ativar` e `/desativar`: muda a situação.

O restante da API está na [proposta do front-end](superpowers/specs/2026-12-31-frontend-react-api-design.md).

## Front-end

As novas telas ficam em `frontend/`, em React com TypeScript. As páginas públicas, as da conta e os locais do organizador já são novos. Os eventos do organizador e a administração ainda são do Thymeleaf. Com `docker compose up --build`, o front-end é compilado e servido pela própria aplicação, sem passo extra.

Para mudar as telas, use o Vite, que atualiza o navegador a cada arquivo salvo.

Precisa do Node 24.15 ou mais novo, e da aplicação rodando em `localhost:8080`, de onde vêm os dados e as imagens:

```bash
cd frontend
npm ci
npm run dev
```

Abra <http://localhost:5173>. As páginas que ainda não são React vêm da aplicação, no mesmo endereço. Rodando só pela IDE ou pelo Maven, `localhost:8080/eventos` avisa que o front-end não foi compilado.

Em <http://localhost:5173/referencia> fica a página com todos os componentes, cores, letras e espaços. Ela só existe em desenvolvimento. Se a aplicação estiver em outro endereço, defina `AGENDA_SERVIDOR`.

- **Estilo:** use os valores de `src/estilos/tokens.css`, e não números ou cores soltas. Cada componente tem o seu `.module.css`.
- **Testes e verificação:** `npm test`, `npm run lint` e `npm run build`.
- **Testes no navegador:** `npm run e2e`, com a aplicação no ar pelo `docker compose up --build` e o Chrome instalado. A cada execução, eles criam duas contas `teste-…@agenda.local`, com um pedido de organizador cada, e dois locais desativados. Use só em ambiente de desenvolvimento.
- **Quando a API mudar,** atualize o contrato e os tipos. Sem isso, o CI falha:

```bash
./mvnw test -Dtest=ContratoApiIntegrationTest -Dcontrato.atualizar=true
cd frontend && npm run tipos
```

### Prévia dos links

Ao compartilhar um evento, o WhatsApp mostra o título, a data, o local e a ilustração. Ele não executa o React, então o Spring já entrega a página com essas informações no cabeçalho (`PaginaReact`). O texto é escapado, e um evento que não está visível responde 404.

O WhatsApp também não mostra SVG. Por isso, cada ilustração de `static/img/eventos` tem uma cópia em PNG em `static/img/previa`. Ao criar ou mudar uma ilustração, rode `npm run previas` em `frontend/`. Um teste falha se faltar alguma.

### Interações da página inicial

| O que se vê | Nome técnico | Onde está |
|---|---|---|
| Destaque grande que passa sozinho a cada 5 segundos | *Hero carousel* com *autoplay* | `Carrossel` |
| Ponta do próximo destaque | *Peek* | `Carrossel.module.css` |
| Barrinhas que enchem | *Progress indicators* | `Carrossel` |
| Fileira que corre para o lado e encaixa ao parar | *Content rail* com *scroll snap* | `Fileira` |
| Card que cresce com o mouse | *Hover card* | `CardEvento.module.css` |
| Janela de detalhes sobre a agenda | *Quick view* em *modal* | `DetalhesRapidos` e `Janela` |
| Filtros em cápsula | *Filter chips* | `BarraDeFiltros` |
| Busca enquanto digita | *Live search* com *debounce* de 300 ms | `BarraDeFiltros` |
| Blocos cinza durante a carga | *Skeleton screen* | `CardEsqueleto` |

O carrossel para com o mouse ou o foco em cima, com a janela aberta e no botão de pausa. Quem pede menos movimento no sistema não o vê andar sozinho.

## Configuração

| Variável | Uso | Padrão |
| --- | --- | --- |
| `DB_NAME` | Nome do banco (docker compose) | `agenda` |
| `DB_USER` | Usuário do banco | `agenda` |
| `DB_PASSWORD` | Senha do banco | `agenda` |
| `DB_URL` | Endereço JDBC, ao rodar sem o compose | `jdbc:postgresql://localhost:5432/agenda` |
| `IBGE_IMPORTAR` | Códigos IBGE das cidades cujos bairros serão importados ao iniciar, separados por vírgula | vazio |
| `ADMIN_EMAIL` | E-mail de uma conta já cadastrada, que vira o primeiro admin ao iniciar | vazio |
| `SENHA_DEMO` | Senha dos usuários de demonstração, ao rodar sem o compose | `senha123` |
| `SPRING_PROFILES_ACTIVE` | Perfil do Spring, ao rodar pela IDE ou pelo `.jar`. No `spring-boot:run`, use `-Dspring-boot.run.profiles` | nenhum |

Para trocar o título da página inicial, ajuste `app.onde` em `application.yml` (ex.: `em Olinda`).

Para mudar o intervalo do encerramento automático, ajuste `app.encerramento.intervalo` em `application.yml` (ex.: `PT30M` para 30 minutos). A rotina que cria as datas das séries usa `app.series.intervalo`.

O docker compose lê `DB_NAME`, `DB_USER`, `DB_PASSWORD` e `IBGE_IMPORTAR` de um arquivo `.env`. Use o [`.env.example`](../.env.example) como modelo.

### Bairros e cidades

Os 49 bairros de Maceió vêm prontos na migration `V9`. Para usar outra cidade:

1. Inicie a aplicação com `IBGE_IMPORTAR` igual ao código IBGE do município (7 dígitos). Ex.: `IBGE_IMPORTAR=2611606` para o Recife.
2. Confira no log quantos bairros entraram. Importar de novo não duplica nem apaga nada.
3. Troque `app.cidade-ibge` e `app.onde` em `application.yml`. As telas mostram os bairros de uma cidade por vez.

Os dados são do Censo 2022, na API pública do IBGE. Alguns municípios, como São Paulo e Brasília, não têm bairros nessa base. Se o IBGE estiver fora do ar, o erro vai para o log e a aplicação sobe normalmente.

## Produção

Sem o perfil `dev`, valem as regras de produção:

- `DB_URL`, `DB_USER` e `DB_PASSWORD` são obrigatórias. A aplicação não sobe se faltar alguma ou se a senha for a de exemplo. Os padrões da tabela acima só valem no perfil `dev` e no compose de desenvolvimento.
- O cookie de sessão só trafega por HTTPS. Sem HTTPS, o login não funciona.
- A política de conteúdo (CSP) bloqueia scripts e estilos escritos dentro do HTML. Nas telas antigas, coloque os estilos em `static/css`.
- Em telas de até 1100 px, cada linha de `.tabela` vira um cartão. Todo `<td>` precisa de `data-rotulo` com o nome da coluna.

Proteção de contas:

- **Login:** até 5 tentativas por conta e endereço, e 30 por endereço, a cada 15 minutos.
- **Cadastro:** até 20 envios por endereço a cada hora.
- Acima do limite, a resposta é o erro 429. Reiniciar a aplicação zera a contagem.
- Desativar uma conta ou mudar o papel dela encerra as sessões abertas no próximo acesso. Os locais e eventos dela continuam no ar.

### Em um servidor próprio (VPS)

Precisa de Docker, das portas 80 e 443 livres e de um domínio apontando para o servidor.

1. Copie `.env.example` para `.env` e defina `DOMINIO` e uma `DB_PASSWORD` nova. Se a senha tiver `$`, escreva-a entre aspas simples.
2. Suba tudo:

```bash
docker compose -f docker-compose.prod.yml up -d --build
```

O Caddy obtém e renova o certificado HTTPS sozinho. Só ele fica exposto na internet.

### Primeiro admin

1. Cadastre-se pelo site.
2. Defina `ADMIN_EMAIL` com o e-mail dessa conta e suba de novo. O log confirma a promoção.
3. Entre na conta e abra **Administração**.

A variável só tem efeito enquanto não existir nenhum admin. Cadastre-se antes de divulgar o endereço: o site não confirma e-mails, então outra pessoa poderia criar uma conta com o seu.

### Backup

O serviço `backup` do `docker-compose.prod.yml` salva o banco uma vez por dia na pasta `backups` e guarda os últimos 14 dias. Mude com `BACKUP_PASTA` e `BACKUP_DIAS` no `.env`.

- **Conferir:** `docker compose -f docker-compose.prod.yml ps` mostra o serviço como `unhealthy` se o último backup tiver mais de 26 horas. O motivo aparece em `logs backup`.
- **Fazer um agora**, por exemplo antes de atualizar o site: `docker compose -f docker-compose.prod.yml exec backup sh /scripts/backup.sh agora`

**Copie os arquivos para outro lugar.** Eles ficam no mesmo servidor do banco: se o disco falhar, os dois se perdem. Os arquivos têm e-mails e hashes de senha, então guarde-os em local privado.

Para restaurar:

```bash
docker compose -f docker-compose.prod.yml stop app
docker compose -f docker-compose.prod.yml exec backup ls /backups
docker compose -f docker-compose.prod.yml exec backup sh /scripts/restaurar.sh NOME-DO-ARQUIVO.dump
docker compose -f docker-compose.prod.yml start app
```

O banco atual não é apagado: ele é renomeado, e o comando mostra o novo nome. Tudo o que foi cadastrado depois do backup fica só nele.

O CI testa o backup e a restauração a cada push. Para rodar na sua máquina, com o Docker aberto: `bash scripts/testar-backup.sh`

### Em outra hospedagem

Defina as três variáveis do banco e use o `Dockerfile`. O proxy da hospedagem precisa enviar `X-Forwarded-Proto` e alcançar a aplicação por um IP de rede interna. Se o HTTPS não usar a porta 443, ele também precisa enviar `X-Forwarded-Port`.

O proxy deve informar o IP do visitante em `X-Forwarded-For` e descartar o valor que o visitante mandar. Sem isso, o limite de tentativas trataria todos como um só visitante.

### Ainda falta antes de abrir ao público

- Trocar o texto do rodapé, que apresenta os locais e eventos como fictícios.
- Copiar os backups para fora do servidor.

## Testes

```bash
./mvnw verify
```

São 211 testes: 98 unitários e 113 de integração. Dos unitários, 46 são variações de URL verificadas por `EventoFormTest`. Os de integração usam Testcontainers e precisam de Docker. Sem Docker, eles são pulados e só os unitários rodam. No GitHub Actions, todos rodam a cada pull request e a cada push na `main`.

## Stack

| Camada | Tecnologia |
| --- | --- |
| Linguagem | Java 21 |
| Framework | Spring Boot 3.5 (Web, Validation, Data JPA) |
| Páginas públicas | React, TypeScript, Vite, React Router e TanStack Query |
| Outras telas | Thymeleaf + CSS próprio |
| API | REST em JSON, documentada com OpenAPI (springdoc) |
| Segurança | Spring Security com login por sessão e CSRF |
| Banco | PostgreSQL 16 |
| Migrations | Flyway |
| Testes | JUnit 5, Mockito, Testcontainers |
| Infra | Docker, docker-compose, GitHub Actions |

## Estrutura

```text
br.com.agendacultural
├── config/      segurança, fuso horário, relógio, dados de demonstração
├── shared/      exceções e utilitários (slug)
├── usuario/     cadastro, login, pedidos de organizador e administração
├── auditoria/   registro de quem fez cada ação administrativa
├── catalogo/    cidades, bairros (com importador do IBGE) e categorias
├── local/       CRUD de locais (público + área do organizador)
└── evento/      CRUD de eventos, séries recorrentes, filtros da agenda e ciclo de status
```

O front-end fica fora do código Java, em `frontend/src`: `api/` (contrato e chamadas), `componentes/`, `paginas/`, `estilos/` e `util/`.

As ilustrações em `static/img` foram feitas para este projeto. As fontes em `static/fonts` usam a licença SIL OFL 1.1.

As migrations ficam em `src/main/resources/db/migration`. Elas já criam as tabelas de favoritos e seguidores, que ainda não têm tela nem regra na aplicação.

## Decisões de arquitetura

Toda decisão tem um ganho e um custo.

| Decisão | Vantagem | Custo |
| --- | --- | --- |
| **Organização por domínio:** cada pacote reúne entidade, repositório, service e controller do seu assunto. | Uma mudança em eventos fica quase toda em um só pacote. | Os pacotes dependem uns dos outros, e é preciso cuidar dessas ligações. |
| **Telas no servidor com Thymeleaf** | Um só projeto para desenvolver, testar e publicar. | Não há API REST para um aplicativo ou front-end separado consumir. |
| **Login por sessão com CSRF** | Combina com telas no servidor e dispensa guardar token no navegador. | A sessão fica na memória do servidor, o que dificulta usar várias instâncias. |
| **Datas em UTC:** o banco guarda `timestamptz`, e o fuso `America/Sao_Paulo` entra só na leitura do formulário e na tela. | Os horários não dependem do fuso do servidor. | Toda entrada e saída de data precisa passar pela conversão. |
| **Regras na entidade:** `Evento` valida período, preço e transições de status. | A regra fica em um só lugar e é testada sem banco. | A entidade cresce junto com as regras. |
| **Regra de posse:** além do papel exigido na rota, o service confere o dono do registro. | Um organizador não altera dados de outro. | Cada operação nova precisa lembrar dessa conferência. |
| **Exclusão lógica:** locais são desativados e eventos publicados são cancelados. | O histórico é preservado. | As consultas públicas precisam filtrar o que está inativo. |
| **Filtros com `Specification`** | Os filtros se combinam sem um método para cada combinação. | O código é menos direto de ler que um método `findBy`. |
| **`@EntityGraph` nas listagens** | Evita uma consulta extra por evento (N+1). | É preciso manter a lista de relações carregadas em dia com a tela. |
| **Encerramento em um único `UPDATE`**, disparado por `@Scheduled` ao iniciar e a cada hora | Não carrega eventos na memória, e duas instâncias rodando juntas não causam erro nem efeito extra. | A regra fica na consulta, fora da entidade, e o `@PreUpdate` não dispara. O status pode atrasar até uma hora, mas a agenda não é afetada, porque já filtra pelo horário de fim. |
| **Evento recorrente como série + um evento por data** ([detalhes](decisoes/eventos-recorrentes.md)) | Cada data pode ser cancelada ou remarcada sozinha, e agenda, filtros e encerramento funcionam sem mudança. | Os dados se repetem em cada data, e mudar todas exige editar uma a uma. |
| **Evento publicado não aceita fim no passado** | Um erro de digitação na edição não encerra o evento para sempre. | Não dá para corrigir os dados de um evento que já terminou. |
| **Bairro identificado pelo código do IBGE**, e não pelo nome | Reimportar não duplica, e cidades com dois bairros de mesmo nome funcionam. | Bairros de mesmo nome na mesma cidade aparecem iguais no filtro. |
| **Local desativado tira do ar também o link direto dos seus eventos** | Agenda, página do local e página do evento seguem a mesma regra. | Quem guardou o link vê "Página não encontrada", sem saber o motivo. Ao reativar o local, o link volta. |
| **Limite da senha em bytes** (`@MaxBytes`), igual ao do BCrypt | O cadastro avisa no campo em vez de falhar. | A regra é menos intuitiva: letras com acento e emojis contam mais de um. |
| **Caractere nulo barrado no firewall do Spring Security** | Uma regra só protege todas as consultas e formulários. | A resposta é um erro 400 genérico, sem apontar o campo. |
| **Produção é o padrão, e o perfil `dev` é quem afrouxa** | Esquecer uma variável impede a aplicação de subir, em vez de deixá-la insegura. | Rodar pela IDE exige escolher o perfil `dev`. |
| **CSP sem código embutido no HTML** | Um script injetado em uma página não executa. | Todo JavaScript precisa ficar em arquivo próprio. |
| **Limite de login por conta e endereço**, e não só por conta | Ninguém tranca a conta de outra pessoa errando a senha dela. | Um ataque vindo de muitos endereços ao mesmo tempo é só freado. |
| **Sessão comparada com o banco a cada página** | Desativar uma conta ou mudar o papel vale na hora. | Uma consulta a mais, por chave primária, em cada página de quem está logado. |
| **Primeiro admin por variável de ambiente**, a partir de uma conta já cadastrada | Não existe senha padrão de admin em produção. | Exige reiniciar a aplicação uma vez. |
| **Ações do admin ficam na tabela `auditoria`** | Dá para saber quem aprovou um pedido ou desativou uma conta. | Ainda não há tela: a consulta é feita no banco. |
| **Restaurar em um banco novo e só depois trocar os nomes** | Um arquivo ruim não estraga o banco atual, e dá para voltar atrás. | Ocupa o dobro do espaço até o banco anterior ser apagado à mão. |

## Roadmap

- [x] Esqueleto, migrations do MVP, login por sessão
- [x] CRUD de locais e eventos, agenda com filtros e paginação
- [x] Job que encerra eventos passados
- [x] Eventos recorrentes (semanais e quinzenais)
- [ ] Editar todas as datas de uma série e repetição mensal
- [x] Bairros de Maceió e importador do IBGE
- [ ] Filtro por cidade
- [ ] Link para a página de compra do ingresso
- [x] Primeira revisão de segurança do código
- [x] Configuração de segurança do ambiente de produção
- [x] Limite de tentativas de login e fim da sessão de contas desativadas
- [x] Backup automático do banco
- [x] API REST pública
- [ ] Telas em React (etapas na [proposta](superpowers/specs/2026-12-31-frontend-react-api-design.md))
- [ ] Deploy público
- [ ] Favoritos e seguir locais
- [x] Solicitação de perfil organizador e gestão de contas pelo admin
