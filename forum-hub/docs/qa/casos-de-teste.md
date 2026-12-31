# Matriz de Rastreabilidade e Casos de Teste — FórumHub API

## 1. Matriz de Rastreabilidade (100% de Cobertura)

| ID Requisito | Descrição Resumida | Caso de Uso / Fluxo | Casos de Teste Vinculados |
|---|---|---|---|
| `RF-001` | Cadastro público (BCrypt, e-mail único lowercase) e login JWT | Autenticação | `CT-001`, `CT-002`, `CT-003`, `CT-004` |
| `RF-002` | CRUD de tópicos autenticado, paginação, filtros, duplicidade e autoria | Tópicos | `CT-006`, `CT-007`, `CT-008`, `CT-009` |
| `RF-003` | CRUD de respostas, bloqueio em tópico `FECHADO` e solução única | Respostas | `CT-010`, `CT-011`, `CT-012`, `CT-013`, `CT-014` |
| `RF-004` | Perfil do usuário (`GET/PUT/DELETE /usuarios/me`) com *soft delete* | Usuários | `CT-015`, `CT-016` |
| `RF-005` | Erros RFC 7807 (`ProblemDetail`) e Swagger/OpenAPI com Bearer JWT | Infra / API | `CT-003`, `CT-017` |
| `RNF-001` | Stack Spring Boot 3.5 / Java 21+ / camadas / DTOs `record` | Build & Arquitetura | `CT-001`..`CT-018` |
| `RNF-002` | Migrations Flyway (`V1`, `V2`, `V3`) + validação JPA | Persistência | `CT-001`..`CT-017` |
| `RNF-003` | Suíte automatizada JUnit 5 + Mockito + `MockMvc` (50/50) | Qualidade | `CT-001`..`CT-017` |
| `RNF-004` | Segredos externalizados + Docker multi-stage non-root + Compose | Infra / Docker | `CT-018` |
| `RI-001` *(Inverso)* | Zero senha em texto puro ou exposição do campo `senha` em JSON | Segurança | `CT-001`, `CT-015` |
| `RI-002` *(Inverso)* | Zero `500`/NPE em token ausente, malformado, expirado ou usuário inativo | Segurança JWT | `CT-005`, `CT-016` |
| `RI-003` *(Inverso)* | Zero IDOR / quebra de autoria em tópicos, respostas e solução | Controle de Acesso | `CT-009`, `CT-013`, `CT-014` |
| `RI-004` *(Inverso)* | Zero vazamento de segredos hardcoded no repositório | Segurança / Git | `CT-018` |
| `RI-005` *(Inverso)* | Zero resposta órfã (integridade referencial `topico_id`/`autor_id`) | Integridade BD | `CT-011` |

---

## 2. Tabela de Casos de Teste (Regra 50/50 — Positivos e Negativos)

| ID | Requisito / Cenário | Pré-condições | Dados de Entrada | Procedimento (Passos) | Resultado Esperado | Status |
|---|---|---|---|---|---|---|
| `CT-001` | `RF-001` + `RI-001` — Cadastro válido | E-mail inédito | `nome`, `email` em maiúsculas, `senha >= 8` | `POST /auth/register` | `201 Created`, e-mail salvo em lowercase, hash BCrypt (`$2...`) no BD, token Bearer retornado e ausência de `senha` no JSON | `Aprovado` |
| `CT-002` | `RF-001` — E-mail duplicado *(Negativo)* | E-mail já cadastrado | Mesmo e-mail de `CT-001` | `POST /auth/register` | `409 Conflict` em `application/problem+json` (`ProblemDetail`) | `Aprovado` |
| `CT-003` | `RF-001` + `RF-005` — Payload inválido e JSON malformado *(Negativo)* | Nenhuma | Campos vazios/senha `< 8` e JSON quebrado | `POST /auth/register` | `400 Bad Request` (`ProblemDetail`) com array `errors` na validação e título `JSON malformado` no JSON inválido | `Aprovado` |
| `CT-004` | `RF-001` — Login válido e senha incorreta *(Positivo/Negativo)* | Usuário ativo | Credenciais corretas e incorretas | `POST /auth/login` | `200 OK` com JWT nas válidas; `401 Unauthorized` com mensagem genérica `"Credenciais inválidas."` nas inválidas | `Aprovado` |
| `CT-005` | `RI-002` — Tokens ausentes, malformados e expirados *(Negativo)* | Nenhuma | Sem header, Bearer inválido, JWT expirado | `GET /usuarios/me`, `GET /topicos` | `401 Unauthorized` (`ProblemDetail`), nunca `500` nem `NullPointerException` | `Aprovado` |
| `CT-006` | `RF-002` — Criação, listagem paginada e filtros de tópicos | Usuário autenticado | `titulo`, `mensagem`, `curso`, filtros `curso` e `ano` | `POST /topicos`, `GET /topicos?curso=&ano=` | `201 Created` (`status=ABERTO`, `Location`), `200 OK` ordenado por `dataCriacao DESC` com `autorNome` e `totalRespostas` | `Aprovado` |
| `CT-007` | `RF-002` — Duplicidade de tópico *(Negativo)* | Tópico já existente | Mesmo `titulo` e `mensagem` (*case-insensitive* + `trim`) | `POST /topicos` (e `PUT` colidindo com outro tópico) | `409 Conflict` (`ProblemDetail`) | `Aprovado` |
| `CT-008` | `RF-002` — Detalhe existente e inexistente *(Positivo/Negativo)* | Tópico criado | ID válido e ID `999999` | `GET /topicos/{id}` | `200 OK` para existente; `404 Not Found` (`ProblemDetail`) para inexistente | `Aprovado` |
| `CT-009` | `RF-002` + `RI-003` — Edição/exclusão por autor vs outro usuário *(Anti-IDOR)* | 2 usuários autenticados | `PUT` e `DELETE` em tópico alheio e próprio | `PUT /topicos/{id}`, `DELETE /topicos/{id}` | `403 Forbidden` para terceiro; `200 OK` e `204 No Content` para o autor | `Aprovado` |
| `CT-010` | `RF-003` — Criação e listagem de respostas em tópico aberto | Tópico `ABERTO` | `mensagem` válida | `POST /topicos/{id}/respostas`, `GET /topicos/{id}/respostas` | `201 Created` (`solucao=false`), listagem `200 OK` e `totalRespostas` atualizado no tópico | `Aprovado` |
| `CT-011` | `RF-003` + `RI-005` — Resposta em tópico inexistente *(Negativo)* | Usuário autenticado | `topicoId = 999999` | `POST /topicos/999999/respostas` | `404 Not Found` (impede resposta órfã) | `Aprovado` |
| `CT-012` | `RF-003` — Bloqueio de resposta em tópico `FECHADO` *(Negativo)* | Tópico com `status=FECHADO` | `mensagem` válida | `POST /topicos/{id}/respostas` | `409 Conflict` (`ProblemDetail`) | `Aprovado` |
| `CT-013` | `RF-003` + `RI-003` — Solução única por tópico e bloqueio por terceiro | Tópico com 2 respostas | Autor do tópico vs respondente | `PATCH /respostas/{id}/solucao` | `403 Forbidden` para não-autor do tópico; `200 OK` para autor (R1 `solucao=true` e tópico `RESPONDIDO`; ao marcar R2, R1 volta para `solucao=false` e R2 fica `true`) | `Aprovado` |
| `CT-014` | `RF-003` + `RI-003` — Edição/exclusão de resposta por autor vs terceiro *(Anti-IDOR)* | Resposta criada por Bruno | Alice (autora do tópico) vs Bruno (autor da resposta) | `PUT /respostas/{id}`, `DELETE /respostas/{id}` | `403 Forbidden` para Alice; `200 OK` e `204 No Content` para Bruno | `Aprovado` |
| `CT-015` | `RF-004` + `RI-001` — Consulta e atualização de nome/senha com BCrypt | Usuário autenticado | Novo `nome` e nova `senha` | `GET /usuarios/me`, `PUT /usuarios/me`, `POST /auth/login` | `200 OK` sem expor `senha`; senha antiga retorna `401` e nova senha retorna `200` | `Aprovado` |
| `CT-016` | `RF-004` + `RI-002` — Soft delete de conta (`ativo = false`) | Usuário autenticado com tópico publicado | JWT válido antes do delete | `DELETE /usuarios/me`, `GET /usuarios/me`, `POST /auth/login` | `204 No Content`; usuário permanece no BD com `ativo=false` e tópico preservado; JWT antigo e novo login retornam `401 Unauthorized` | `Aprovado` |
| `CT-017` | `RF-005` — Documentação OpenAPI / Swagger | Aplicação iniciada | Requisição pública | `GET /v3/api-docs` | `200 OK` com `info.title = "FórumHub API"` e `securitySchemes.bearer-key.scheme = "bearer"` | `Aprovado` |
| `CT-018` | `RNF-004` + `RI-004` — Validação Docker Compose e ausência de segredos | `Dockerfile`, `docker-compose.yml`, `.env.example` | `docker compose --env-file .env.example config --quiet` | Executar comando e auditar `application.properties` | Exit code `0` (`DOCKER_COMPOSE_VALID`), usuário non-root no `Dockerfile` e zero credenciais hardcoded | `Aprovado` |
