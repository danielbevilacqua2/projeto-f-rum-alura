# Especificação de Requisitos — FórumHub (API REST em Spring Boot 3)

## 1. Visão Geral e Objetivo de Negócio
Construir uma API REST profissional de fórum de dúvidas em **Java 21+ (compatível com Java 25) + Spring Boot 3.5.x**, permitindo que estudantes e desenvolvedores criem contas, autentiquem-se via JWT, publiquem tópicos de discussão e interajam por meio de respostas vinculadas aos tópicos. O sistema deve garantir integridade relacional, controle de autoria (anti-IDOR), tratamento padronizado de erros e execução reproduzível via Docker.

### Escopo
- **Incluído:** Cadastro público e login com BCrypt + JWT, gestão de perfil do usuário autenticado (com *soft delete*), CRUD completo de Tópicos (com paginação e filtros) e Respostas vinculadas a Tópicos e Autores, marcação de resposta única como solução, bloqueio de novas respostas em tópicos fechados, tratamento global de erros com RFC 7807 (`ProblemDetail`), documentação OpenAPI/Swagger, migrations Flyway, testes automatizados e empacotamento Docker (`Dockerfile` + `docker-compose.yml`).
- **Fora de Escopo (Não implementar nesta versão):** Frontend web, envio de e-mails de recuperação de senha, upload de anexos/imagens e login social (OAuth).

---

## 2. Decisões Arquiteturais e de Negócio Confirmadas
1. **Proteção de Rotas:** Todas as rotas de negócio — incluindo `GET /topicos`, `GET /topicos/{id}` e `GET /topicos/{topicoId}/respostas` — exigem Bearer JWT válido. São públicas apenas `POST /auth/register`, `POST /auth/login`, Swagger/OpenAPI (`/swagger-ui.html`, `/swagger-ui/**`, `/v3/api-docs/**`) e healthcheck (`/actuator/health`).
2. **Encerramento de Conta (Soft Delete):** `DELETE /usuarios/me` aplica *soft delete* (`ativo = false`), preservando o histórico de tópicos e respostas no banco de dados e invalidando imediatamente login e tokens JWT previamente emitidos para esse usuário (retornando `401 Unauthorized`).
3. **Solução Única por Tópico:** `PATCH /respostas/{id}/solucao` permite apenas **1 resposta marcada como solução por tópico**, desmarcando automaticamente qualquer solução anterior do mesmo tópico.
4. **Tópicos Fechados:** Tópicos com status `FECHADO` bloqueiam a criação de novas respostas (`POST /topicos/{topicoId}/respostas`), retornando `409 Conflict`.
5. **Duplicidade de Tópicos:** Validada na camada de serviço de forma *case-insensitive* com `trim` em `titulo` + `mensagem`, tanto no `POST /topicos` quanto no `PUT /topicos/{id}` (ignorando o próprio ID), sem constraint `UNIQUE` em coluna `TEXT` no MySQL.

---

## 3. Requisitos Funcionais (RF)

### RF-001 — Cadastro Público e Autenticação JWT
O sistema deve expor rotas públicas para **Cadastro** (`POST /auth/register`) e **Login** (`POST /auth/login`), exigindo **Nome**, **E-mail** (único e normalizado em minúsculas) e **Senha** (mínimo 8 caracteres). A senha deve ser criptografada com `BCryptPasswordEncoder` antes da persistência.

- **Critério de Aceite 1 (Cadastro):**
  - **Dado** dados válidos e e-mail ainda não cadastrado
  - **Quando** enviar `POST /auth/register`
  - **Então** o usuário deve ser salvo com `ativo = true` e senha em hash BCrypt, retornando HTTP `201 Created` com os dados públicos do usuário (sem `senha`) e o token JWT.
- **Critério de Aceite 2 (E-mail Duplicado):**
  - **Dado** um e-mail já existente no banco
  - **Quando** tentar cadastrar novamente
  - **Então** a API deve retornar HTTP `409 Conflict` em formato `ProblemDetail`.
- **Critério de Aceite 3 (Login):**
  - **Dado** credenciais válidas de usuário ativo em `POST /auth/login`
  - **Quando** a senha corresponder ao hash BCrypt
  - **Então** a API deve retornar HTTP `200 OK` com um JWT assinado e tempo de expiração configurável; em caso de falha ou usuário inativo (`ativo = false`), retornar HTTP `401 Unauthorized` com mensagem genérica.

### RF-002 — CRUD de Tópicos com Paginação e Integridade
Usuários autenticados podem **Criar, Listar (paginado), Detalhar, Atualizar e Excluir** tópicos contendo `titulo`, `mensagem`, `curso`, `status` (`ABERTO`, `RESPONDIDO`, `FECHADO`), `dataCriacao` (`LocalDateTime`) e vínculo `@ManyToOne` com o `Usuario` autor (extraído exclusivamente do JWT).

- **Critério de Aceite 1 (Listagem e Filtros):**
  - **Dado** tópicos cadastrados no banco
  - **Quando** consultar `GET /topicos` autenticado, com paginação (`Pageable`) e filtros opcionais por `curso` e `ano`
  - **Então** a API deve retornar os tópicos ordenados por `dataCriacao` descendente com o nome do autor e contagem de respostas.
- **Critério de Aceite 2 (Regra de Duplicidade):**
  - **Dado** que já existe um tópico com o mesmo `titulo` e `mensagem` (*case-insensitive* + `trim`)
  - **Quando** tentar cadastrar (`POST`) ou atualizar outro tópico (`PUT`) com a mesma combinação
  - **Então** a API deve rejeitar com HTTP `409 Conflict`.
- **Critério de Aceite 3 (Controle de Autoria):**
  - **Dado** um usuário autenticado tentando editar (`PUT /topicos/{id}`) ou excluir (`DELETE /topicos/{id}`) um tópico criado por outro usuário
  - **Quando** enviar a requisição
  - **Então** a API deve bloquear com HTTP `403 Forbidden`.

### RF-003 — CRUD de Respostas (Comentários) Vinculadas ao Tópico
Usuários autenticados podem **Criar, Listar, Atualizar e Excluir** respostas vinculadas obrigatoriamente a um `Topico` (`topico_id` FK) e ao `Usuario` autor (`autor_id` FK), contendo `mensagem`, `dataCriacao` (`LocalDateTime`) e flag booleana `solucao` (padrão `false`).

- **Critério de Aceite 1 (Criação e Listagem):**
  - **Dado** um tópico existente com status diferente de `FECHADO`
  - **Quando** enviar `POST /topicos/{topicoId}/respostas`
  - **Então** a resposta deve ser persistida vinculada ao tópico e ao usuário autenticado, retornando HTTP `201 Created`, e aparecer em `GET /topicos/{topicoId}/respostas`.
- **Critério de Aceite 2 (Bloqueio em Tópico Fechado):**
  - **Dado** um tópico com status `FECHADO`
  - **Quando** tentar enviar `POST /topicos/{topicoId}/respostas`
  - **Então** a API deve rejeitar com HTTP `409 Conflict` em formato `ProblemDetail`.
- **Critério de Aceite 3 (Marcar como Solução Única):**
  - **Dado** uma resposta em um tópico
  - **Quando** o **autor do tópico** acionar `PATCH /respostas/{id}/solucao`
  - **Então** qualquer resposta anterior marcada como solução nesse tópico deve ser desmarcada (`solucao = false`), a resposta alvo deve ser marcada como `solucao = true` e o status do tópico atualizado para `RESPONDIDO`; se outro usuário tentar essa ação, retornar HTTP `403 Forbidden`.
- **Critério de Aceite 4 (Controle de Autoria em Respostas):**
  - **Dado** um usuário autenticado tentando editar (`PUT /respostas/{id}`) ou excluir (`DELETE /respostas/{id}`) uma resposta criada por outro usuário
  - **Quando** enviar a requisição
  - **Então** a API deve bloquear com HTTP `403 Forbidden`.

### RF-004 — Gestão do Próprio Perfil de Usuário (com Soft Delete)
O usuário autenticado pode consultar seu perfil (`GET /usuarios/me`), atualizar nome/senha (`PUT /usuarios/me`, sempre aplicando BCrypt na nova senha) e encerrar a própria conta (`DELETE /usuarios/me`) via *soft delete* (`ativo = false`).

- **Critério de Aceite 1 (Atualização de Senha):**
  - **Dado** um usuário autenticado
  - **Quando** atualizar sua senha em `PUT /usuarios/me`
  - **Então** a nova senha deve ser gravada em hash BCrypt e o login subsequente deve funcionar apenas com a nova senha.
- **Critério de Aceite 2 (Soft Delete e Invalidação de Acesso):**
  - **Dado** um usuário autenticado com tópicos/respostas publicados
  - **Quando** acionar `DELETE /usuarios/me`
  - **Então** o registro do usuário deve permanecer no banco com `ativo = false` (preservando tópicos/respostas), retornando `204 No Content`, e qualquer nova requisição com o token JWT anterior ou tentativa de login deve retornar `401 Unauthorized`.

### RF-005 — Tratamento Global de Erros e Documentação OpenAPI/Swagger
A API deve padronizar todos os erros com `@RestControllerAdvice` usando **RFC 7807 (`ProblemDetail`)** cobrindo `400` (validação e JSON malformado), `401` (credenciais/token inválido, expirado ou usuário inativo), `403` (acesso negado/autoria), `404` (recurso inexistente) e `409` (conflito de unicidade ou estado inválido como tópico fechado). A documentação interativa deve estar acessível via Swagger UI (`/swagger-ui.html`) com metadados `Info` e botão `Authorize` (Bearer JWT).

---

## 4. Requisitos Não Funcionais (RNF)

- **RNF-001 (Stack e Arquitetura Limpa):** Java 21+ (compatível com Java 25), Spring Boot 3.5.x, Maven na **raiz do repositório**, pacote base `br.com.bevilacqua.forumhub`, organização em camadas (`controller`, `service`, `domain`/`repository`, `infra/security`, `infra/exception`, `infra/springdoc`) e DTOs com Java `record`.
- **RNF-002 (Banco Relacional e Migrations):** MySQL 8 com versionamento obrigatório de schema via **Flyway** (`V1` usuários com `ativo`, `V2` tópicos com FK para usuários, `V3` respostas com FKs para tópicos e usuários).
- **RNF-003 (Testes Automatizados):** Suíte de testes com JUnit 5 + Mockito + `MockMvc` (com banco em memória H2 em modo MySQL no perfil `test`), cobrindo fluxos positivos e negativos (regra 50/50) de autenticação, JWT inválido (`401` sem `500`), soft delete, CRUD, duplicidade (`409`), tópico fechado (`409`), solução única e bloqueio anti-IDOR (`403`).
- **RNF-004 (Segredos e Empacotamento Docker):** Zero credenciais hardcoded em `application.properties`; todas as variáveis sensíveis (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`) externalizadas com `.env.example` documentado e `.env` no `.gitignore`. `Dockerfile` multi-stage executando como usuário *non-root* e `docker-compose.yml` orquestrando API + MySQL com volume persistente e `healthcheck`.

---

## 5. Requisitos Inversos (RI — O que o sistema NUNCA pode fazer)

- **RI-001 (Zero Senha em Texto Puro ou Exposição de Hash):** O sistema nunca pode salvar senhas sem BCrypt nem incluir o campo `senha`/`password` em qualquer DTO de resposta JSON.
- **RI-002 (Zero Erro 500 ou NullPointerException em Token Inválido):** Tokens malformados, expirados ou pertencentes a usuários inativos/removidos devem retornar sempre `401 Unauthorized` (nunca `500` nem `NullPointerException` no `SecurityFilter`).
- **RI-003 (Zero IDOR / Quebra de Autoria):** Nenhum usuário autenticado pode editar ou excluir tópicos/respostas de outro usuário, nem marcar solução em tópico que não criou.
- **RI-004 (Zero Vazamento de Segredos no Git):** Nenhum arquivo `.env` real, senha de banco ou segredo JWT fraco/hardcoded pode ser commitado no repositório.
- **RI-005 (Zero Resposta Órfã):** O banco e a API nunca devem permitir criar uma resposta sem `topico_id` e `autor_id` válidos com integridade referencial (`FOREIGN KEY`).
