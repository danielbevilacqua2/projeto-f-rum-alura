# FórumHub API (Spring Boot 3)

API REST de fórum de dúvidas desenvolvida em **Java 21+** (compatível com Java 25) e **Spring Boot 3.5**, com autenticação **BCrypt + JWT**, controle de autoria anti-IDOR, versionamento de banco via **Flyway**, tratamento global de erros **RFC 7807 (`ProblemDetail`)**, documentação **OpenAPI/Swagger UI** e empacotamento **Docker**.

## Principais Recursos

- **Autenticação & Segurança (`RF-001`, `RI-001`, `RI-002`):**
  - `POST /auth/register` — cadastro público com normalização de e-mail em minúsculas, senha em hash BCrypt e emissão de JWT (`201 Created`).
  - `POST /auth/login` — validação BCrypt e retorno de Bearer JWT com expiração configurável (`200 OK` / `401 Unauthorized`).
  - Tokens ausentes, malformados, expirados ou de usuários excluídos retornam sempre `401 Unauthorized` em formato `ProblemDetail`.
- **Tópicos (`RF-002`, `RI-003`):**
  - `POST /topicos`, `GET /topicos` (paginação + filtros `curso` e `ano` + ordenação `dataCriacao DESC` + contagem de respostas), `GET /topicos/{id}`, `PUT /topicos/{id}`, `DELETE /topicos/{id}`.
  - Bloqueio de duplicidade (`titulo` + `mensagem` -> `409 Conflict`) e controle de autoria (`403 Forbidden`).
- **Respostas (`RF-003`, `RI-003`, `RI-005`):**
  - `POST /topicos/{topicoId}/respostas`, `GET /topicos/{topicoId}/respostas`, `PUT /respostas/{id}`, `DELETE /respostas/{id}`, `PATCH /respostas/{id}/solucao`.
  - Apenas o autor do tópico pode marcar uma resposta como solução (solução única por tópico, desmarcando a anterior automaticamente e alterando o tópico para `RESPONDIDO`). Tópicos `FECHADO` bloqueiam novas respostas (`409 Conflict`).
- **Perfil do Usuário (`RF-004`):**
  - `GET /usuarios/me`, `PUT /usuarios/me` (atualização de nome/senha com BCrypt), `DELETE /usuarios/me` (*soft delete* com `ativo = false`, preservando histórico e invalidando login/JWT com `401`).
- **Erros Padronizados & Documentação (`RF-005`):**
  - `@RestControllerAdvice` com `ProblemDetail` (`400`, `401`, `403`, `404`, `409`, `500`).
  - Swagger UI em `/swagger-ui.html` com botão **Authorize (Bearer JWT)**.

## Execução com Docker Compose

1. Copie o arquivo de exemplo de variáveis de ambiente e ajuste os segredos:
   ```bash
   cp .env.example .env
   ```
2. Suba a API e o MySQL 8:
   ```bash
   docker compose up --build -d
   ```
3. Acesse a documentação interativa:
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - OpenAPI JSON: `http://localhost:8080/v3/api-docs`
   - Healthcheck: `http://localhost:8080/actuator/health`

## Executando Testes Automatizados

Os testes executam com JUnit 5, Mockito, `MockMvc` e H2 em modo MySQL executando todas as migrations Flyway (`V1`, `V2`, `V3`):

```bash
mvn test
```
