# Front-end em React e API REST

**Situação:** aprovado em 31/12/2026. Etapas 0 e 1 prontas. Etapa 2 em andamento: base e página inicial prontas, faltam evento e locais.

**Objetivo:** ter telas interativas, com um carrossel de eventos no estilo dos serviços de streaming, alimentadas por uma API REST. Quem visita deve descobrir eventos sem precisar saber o que procurar.

**Protótipo visual:** [Agenda com carrossel](https://claude.ai/artifact/9phEiNKFMrvCD2ADZwFvoh) (link privado do dono do projeto).

## Decisões aprovadas

1. Front-end separado, com API REST.
2. O carrossel fica à direita na abertura, no lugar dos bonecos.
3. React com TypeScript e Vite, no mesmo repositório e no mesmo servidor do Spring Boot.
4. Login por sessão, como hoje, em vez de token JWT.
5. Os destaques são automáticos na primeira versão. O admin passa a escolher na etapa 4.
6. A troca é feita tela por tela, com o site sempre no ar.

## Fora do escopo

- Filtro por cidade, link de compra (Sympla), favoritos e envio de imagens. A API deixa espaço para eles.
- Aplicativo de celular, tema escuro e mudança de marca.
- Escolha de hospedagem.

## Caminhos considerados

| Caminho | Vantagem | Custo |
|---|---|---|
| **React + Vite servido pelo Spring Boot (escolhido)** | Um só servidor, um só domínio. Aproveita a sessão e as proteções prontas. | O servidor precisa preencher título e imagem dos links compartilhados. |
| Next.js em servidor próprio | Páginas já chegam prontas do servidor. | Mais um serviço para hospedar, atualizar e proteger, e a sessão passa por dois servidores. |
| Thymeleaf com partes em React | Mudança menor. | Duas formas de fazer tela para sempre, e não entrega a API completa. |

Vue atenderia igualmente. React foi escolhido pela quantidade de material e bibliotecas.

## Arquitetura

```
Navegador ── Caddy (HTTPS) ── Spring Boot ─┬─ /api/v1/**   JSON
                                           ├─ /, /eventos… página do React
                                           └─ PostgreSQL
```

- O código do front-end fica em `frontend/`. O Dockerfile ganha uma etapa que o compila e coloca o resultado dentro da aplicação. Em produção não há Node.
- Em desenvolvimento, o Vite roda em `localhost:5173` e repassa `/api` para o Spring Boot.
- As regras de negócio continuam onde estão, nas entidades e nos services. A API é uma nova porta de entrada para eles.

| Uso | Biblioteca |
|---|---|
| Rotas | React Router |
| Busca e cache de dados da API | TanStack Query |
| Tipos da API | swagger-typescript-api, gerados a partir do OpenAPI |
| Documentação da API | springdoc-openapi 2.x (linha compatível com Spring Boot 3.5) |
| Testes | Vitest e Playwright |
| Estilo | CSS próprio, com os tokens abaixo |

A primeira escolha para os tipos era o openapi-typescript, que deixou de receber correções de segurança. O TypeScript fica na versão 5, porque o typescript-eslint ainda não aceita a 7. O carrossel usa a rolagem do próprio navegador, sem biblioteca, como no protótipo.

## API REST

Tudo em `/api/v1`, com nomes em português, como no resto do projeto.

### Pública

| Método e rota | Devolve |
|---|---|
| `GET /vitrine` | Destaques e fileiras da página inicial, em uma só chamada |
| `GET /eventos` | Lista paginada. Filtros atuais: `periodo`, `categoriaId`, `bairroId`, `gratuito`, `precoMax`, `q`, `pagina` |
| `GET /eventos/{slug}` | Um evento |
| `GET /locais`, `GET /locais/{slug}` | Locais ativos. O segundo inclui os próximos eventos |
| `GET /categorias`, `GET /bairros` | Opções dos filtros |
| `GET /site` | Título da página inicial e fuso das datas |

### Conta

| Método e rota | Faz |
|---|---|
| `GET /csrf` | Entrega o token exigido em toda escrita |
| `POST /sessao`, `DELETE /sessao` | Entra e sai |
| `GET /sessao` | Diz quem está logado: nome e papel |
| `POST /contas` | Cria conta |
| `GET` e `POST /conta/solicitacao` | Vê e envia o pedido de organizador |

### Organizador

| Método e rota | Faz |
|---|---|
| `GET` e `POST /organizador/eventos` | Lista e cria. Com repetição, cria uma série |
| `GET`, `PUT` e `DELETE /organizador/eventos/{id}` | Lê, edita e exclui rascunho |
| `POST /organizador/eventos/{id}/publicar` e `/cancelar` | Muda a situação |
| `GET /organizador/series` | Lista as séries |
| `DELETE /organizador/series/{id}` | Exclui rascunho |
| `POST /organizador/series/{id}/publicar` e `/encerrar` | Muda a situação |
| `GET` e `POST /organizador/locais` | Lista e cria |
| `GET` e `PUT /organizador/locais/{id}` | Lê e edita |
| `POST /organizador/locais/{id}/ativar` e `/desativar` | Muda a situação |

### Administração

| Método e rota | Faz |
|---|---|
| `GET /admin/solicitacoes` | Pedidos em análise |
| `POST /admin/solicitacoes/{id}/aprovar` e `/rejeitar` | Decide |
| `GET /admin/usuarios` | Busca contas, com paginação |
| `POST /admin/usuarios/{id}/desativar` e `/reativar` | Muda a situação |
| `GET` e `PUT /admin/destaques` | Vê e define os destaques, em ordem |

### Regras gerais

- **Respostas próprias:** a API nunca devolve a entidade do banco. Cada resposta é um `record` com os campos escolhidos. E-mail só aparece na administração, e hash de senha, nunca.
- **Datas** em UTC (ISO 8601). A tela mostra no fuso do site, e não no do visitante.
- **Listas paginadas** trazem `itens`, `pagina`, `totalPaginas` e `totalItens`.
- **Erros** no formato Problem Details (RFC 9457). Erros de formulário trazem a lista de campos.

| Código | Quando |
|---|---|
| 400 | Dado inválido |
| 401 | Não está logado, ou a sessão foi encerrada |
| 403 | Sem permissão, ou token CSRF ausente |
| 404 | Não existe ou não está visível |
| 409 | Regra de negócio impede, como cancelar um evento encerrado |
| 429 | Tentativas demais, com `Retry-After` |

- **Documentação navegável** só em desenvolvimento. Em produção fica desligada.

## Segurança

O que muda no código atual:

- **Rotas `/api` sem login respondem 401 em JSON.** Hoje toda rota protegida redireciona para `/login`. O filtro que encerra sessões de contas alteradas segue a mesma regra.
- **O limite de tentativas passa a valer para `POST /sessao` e `POST /contas`.** Hoje ele olha só `/login` e `/registro`. As duas portas somam no mesmo contador enquanto existirem, para uma não servir de atalho para a outra. **Pronto quando** um teste alterna tentativas entre a tela antiga e a API e a sexta recebe 429.
- **A sessão troca de identificador ao entrar**, como o login atual já faz.
- **O token CSRF só é pedido antes da primeira escrita**, para não criar sessão a cada visitante, e de novo depois do login.
- **A política de conteúdo (CSP) não é afrouxada.** O Vite fica configurado para não embutir imagens no código, porque a política as bloquearia.
- **Textos de usuários** são sempre mostrados como texto. `dangerouslySetInnerHTML` fica proibido por regra do lint.
- As permissões continuam verificadas no servidor. Esconder um botão na tela não é proteção.

JWT foi descartado: guardado no navegador, pode ser roubado por script, e desativar uma conta deixaria de valer na hora.

## Links compartilhados e buscadores

O Spring Boot entrega a página do React já com título, descrição e imagem do evento no cabeçalho, para a prévia aparecer no WhatsApp e no Google. O texto é escapado, e evento não visível responde 404. Os endereços atuais (`/eventos/{slug}`, `/locais/{slug}`) não mudam.

O WhatsApp não mostra prévia de imagens SVG, formato das ilustrações atuais. Por isso, cada ilustração ganha uma versão PNG de 1200 x 630, usada só na prévia. Um evento sem imagem usa a do site.

**Pronto quando** um teste garante que toda ilustração tem o seu PNG e que o cabeçalho da página do evento aponta para ele.

## Página inicial

1. **Abertura:** título, busca e filtros à esquerda. À direita, o carrossel com até 6 destaques.
2. **Fileiras:** Hoje, Neste fim de semana, Entrada gratuita e uma por categoria. Fileira com menos de 3 eventos não aparece.
3. **Com busca ou filtro ativo,** as fileiras dão lugar a uma grade com o total de resultados. O filtro vai para o endereço da página, então dá para compartilhar e usar o botão voltar.
4. **Clicar em um evento** abre a janela de detalhes. O endereço muda para o do evento, e abrir esse link direto mostra a página completa.

**Destaques automáticos:** os próximos eventos publicados que tenham imagem, no máximo 2 por categoria e 1 por série. Na etapa 4 o admin escolhe e ordena. As vagas que sobrarem continuam automáticas.

**Situações previstas:** carregando (*skeleton*), sem destaques (o carrossel some e a ilustração atual volta), nenhum resultado, erro com "Tentar de novo" e imagem que não carrega (cor e nome da categoria, como hoje).

## Nomes técnicos das interações

| O que se vê | Nome técnico | Regra |
|---|---|---|
| Destaque grande que passa sozinho | *Hero carousel* com *autoplay* | Troca a cada 5 segundos. Para com o mouse ou o foco em cima e tem botão de pausa |
| Ponta do próximo evento | *Peek* | Mostra que há mais para o lado |
| Barrinhas de progresso | *Progress indicators* | Clicáveis |
| Fileira que corre para o lado | *Content rail* | Arrastar no celular, setas no computador |
| Card que encaixa ao parar | *Scroll snap* | Recurso do navegador |
| Card que cresce com o mouse | *Hover card* | No celular, um toque abre os detalhes |
| Janela de detalhes | *Quick view* em *modal* | Fecha com Esc, com o botão ou clicando fora |
| Filtros em cápsula | *Filter chips* | Sem recarregar a página |
| Busca enquanto digita | *Live search* com *debounce* | Espera 300 ms depois da última tecla |
| Blocos cinza durante a carga | *Skeleton screen* | Evita que a página pule |
| Aviso curto após uma ação | *Toast* | "Evento publicado" |
| Confirmar antes de agir | *Confirmation dialog* | Cancelar, excluir, encerrar e desativar |

**Acessibilidade:** tudo funciona pelo teclado. Quem pede menos movimento no sistema não vê o carrossel andar sozinho.

## Design system

Mantém a identidade: ilustrações, laranja com azul-escuro, títulos em Big Shoulders e textos em Instrument Sans.

| Token | Valores |
|---|---|
| Letras | 14, 16, 18, 24, 32 e 48 px, mais o título da abertura (hoje são 11 tamanhos) |
| Espaços | 4, 8, 12, 16, 24, 32, 48 e 64 px |
| Cantos | 6 (etiqueta), 10 (padrão) e cápsula |
| Cores | As atuais, com nomes para sucesso, erro e neutro, hoje repetidos no código |
| Borda de campo | `#7a7c99`. A atual tem contraste 2,3, e o mínimo recomendado é 3 |

**Componentes:** botão, campo, etiqueta, aviso, card de evento, carrossel, fileira, janela, confirmação, *toast*, *skeleton*, tabela que vira cartões no celular e menu com a página atual marcada.

Uma página de referência reúne todos eles e existe só em desenvolvimento.

## Etapas

Cada etapa é um ou mais PRs e termina com o site funcionando.

| Etapa | Entrega | Pronta quando |
|---|---|---|
| 0 | Tabelas legíveis no celular, nas telas atuais | Nenhuma palavra quebra no meio e as ações ficam visíveis |
| 1 | API pública e documentação OpenAPI | Devolve os mesmos eventos que as telas atuais, com os mesmos filtros |
| 2 | Base do React, design system, página inicial, evento e locais | Substitui as telas públicas, e o link de cada evento mostra a própria ilustração na prévia |
| 3 | Login, cadastro, pedido e área do organizador | Todo o caminho, do cadastro ao evento publicado, funciona em React, com o limite de tentativas na API |
| 4 | Administração, destaques escolhidos e remoção do Thymeleaf | Não resta tela antiga |

Até a etapa 4 convivem telas novas e antigas, com o mesmo endereço, a mesma sessão e o mesmo visual de menu. Passar de uma para outra recarrega a página.

## Testes

- **API:** testes de integração com PostgreSQL para cada rota, incluindo acesso sem permissão e a garantia de que nenhum dado pessoal aparece nas respostas públicas.
- **Telas:** Vitest para lógica e Playwright para os caminhos principais, em computador e celular.
- **Contrato:** o CI falha se os tipos do front-end estiverem diferentes da API.
- Os testes de tela atuais só saem quando a tela correspondente é substituída.

## Riscos

| Risco | Como reduzir |
|---|---|
| Mais código e mais dependências para manter | Poucas bibliotecas, versões travadas e atualização pelo Dependabot |
| Página inicial pesada | Imagens só carregam perto de aparecer. A vitrine é uma chamada só |
| Sem JavaScript, a página não abre | Aceito. Hoje o site funciona sem ele |
| Poucos eventos deixam a página vazia | Fileiras curtas somem, e a grade completa continua disponível |
| A migração parar no meio | Cada etapa é útil sozinha, e as telas antigas só saem quando a nova está pronta |
