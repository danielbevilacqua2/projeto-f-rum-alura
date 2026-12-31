# Plano de Implementação (Tasks) — FórumHub API

Cada tarefa abaixo é sequencial, rastreável aos requisitos em `specs/forum-hub/requirements.md` e possui critério objetivo de verificação.

---

## Fase 1 — Fundação, Schema e Segurança

- [x] **Task 1: Configurar projeto Maven, propriedades externalizadas e higiene Git**
  - **Arquivos:** `pom.xml`, `src/main/resources/application.properties`, `src/test/resources/application-test.properties`, `.env.example`, `.gitignore`
  - **Requisitos:** `RNF-001`, `RNF-004`, `RI-004`
  - **Critério de conclusão:** `mvn test-compile` conclui sem erros e nenhuma credencial hardcoded existe em `application.properties`.

- [x] **Task 2: Criar/atualizar migrations Flyway (`V1`, `V2`, `V3`) com suporte a soft delete e integridade referencial**
  - **Arquivos:** `src/main/resources/db/migration/V1__create-table-usuarios.sql` (incluindo coluna `ativo BOOLEAN NOT NULL DEFAULT TRUE`), `V2__create-table-topicos.sql` (FK `autor_id` sem `ON DELETE CASCADE` para preservar histórico), `V3__create-table-respostas.sql` (FK `topico_id ON DELETE CASCADE` e FK `autor_id`)
  - **Requisitos:** `RNF-002`, `RF-004`, `RI-005`
  - **Critério de conclusão:** Flyway aplica `V1`, `V2` e `V3` sem erros no H2 em modo MySQL e Hibernate `ddl-auto=validate` valida todas as entidades.

- [x] **Task 3: Implementar entidades JPA, Enums, DTOs `record` e Repositories**
  - **Arquivos:** `domain/usuario/*` (incluindo campo `ativo`, método `desativar()` e `isEnabled()` em `Usuario`), `domain/topico/*` (incluindo `estaFechado()` em `Topico`), `domain/resposta/*`, `repository/UsuarioRepository.java` (`findByEmailAndAtivoTrue`), `repository/TopicoRepository.java`, `repository/RespostaRepository.java` (`desmarcarSolucoesDoTopico`)
  - **Requisitos:** `RF-001`, `RF-002`, `RF-003`, `RF-004`, `RNF-001`, `RI-001`
  - **Critério de conclusão:** Compilação limpa e nenhum DTO de resposta contém campos `senha` ou `password`.

- [x] **Task 4: Implementar segurança stateless JWT, EntryPoint/AccessDeniedHandler e validação de usuário ativo**
  - **Arquivos:** `infra/security/TokenService.java`, `CustomUserDetailsService.java`, `SecurityFilter.java` (validando `findByEmailAndAtivoTrue`), `RestAuthenticationEntryPoint.java`, `RestAccessDeniedHandler.java`, `SecurityConfigurations.java` (todas as rotas `/topicos/**`, `/respostas/**` e `/usuarios/**` exigindo JWT)
  - **Requisitos:** `RF-001`, `RF-004`, `RI-002`
  - **Critério de conclusão:** `TokenServiceTest` verde e requisições com token ausente, malformado, expirado ou de usuário inativo retornam sempre `401 Unauthorized` em `ProblemDetail`.

---

## Fase 2 — Serviços, Controllers, Erros RFC 7807 e OpenAPI

- [x] **Task 5: Implementar `GlobalExceptionHandler` (RFC 7807) e `SpringDocConfigurations`**
  - **Arquivos:** `infra/exception/GlobalExceptionHandler.java` (`@Order(Ordered.HIGHEST_PRECEDENCE)`), exceções de domínio (`ResourceNotFoundException`, `ConflictException`, `ForbiddenActionException`), `infra/springdoc/SpringDocConfigurations.java`
  - **Requisitos:** `RF-005`
  - **Critério de conclusão:** Erros `400`, `401`, `403`, `404`, `409` e `500` retornam `application/problem+json` válido e `/v3/api-docs` expõe metadados `Info` + esquema `bearer-key`.

- [x] **Task 6: Implementar `AuthService`, `AuthController`, `UsuarioService` e `UsuarioController` com Soft Delete**
  - **Arquivos:** `service/AuthService.java`, `controller/AuthController.java`, `service/UsuarioService.java` (`excluirConta` executando `usuario.desativar()` em vez de `delete`), `controller/UsuarioController.java`
  - **Requisitos:** `RF-001`, `RF-004`, `RI-001`, `RI-002`
  - **Critério de conclusão:** Cadastro (`201`), duplicidade (`409`), login (`200`/`401`), atualização de senha com BCrypt e *soft delete* (`DELETE /usuarios/me` mantendo registro com `ativo = false` e invalidando login e JWT com `401`) validados por testes.

- [x] **Task 7: Implementar `TopicoService` e `TopicoController`**
  - **Arquivos:** `service/TopicoService.java`, `controller/TopicoController.java`
  - **Requisitos:** `RF-002`, `RI-003`
  - **Critério de conclusão:** CRUD completo funcional, listagem paginada ordenada por `dataCriacao DESC` com filtros `curso`/`ano` e `totalRespostas`, duplicidade *case-insensitive* + `trim` bloqueada no `POST` e no `PUT` (`409`) e bloqueio anti-IDOR (`403`).

- [x] **Task 8: Implementar `RespostaService` e `RespostaController` com bloqueio em tópico fechado e solução única**
  - **Arquivos:** `service/RespostaService.java` (bloquear `POST` com `409 Conflict` se `topico.estaFechado()`; em `marcarComoSolucao`, desmarcar solução anterior do tópico antes de marcar a nova e atualizar status para `RESPONDIDO`), `controller/RespostaController.java`
  - **Requisitos:** `RF-003`, `RI-003`, `RI-005`
  - **Critério de conclusão:** Criação em tópico aberto (`201`), bloqueio em tópico `FECHADO` (`409`), troca de solução mantendo exatamente 1 resposta com `solucao = true` e bloqueios anti-IDOR (`403`) validados por testes.

---

## Fase 3 — Testes Automatizados e Empacotamento Docker

- [x] **Task 9: Implementar e expandir suíte de testes unitários (JUnit 5 + Mockito)**
  - **Arquivos:** `src/test/java/br/com/bevilacqua/forumhub/infra/security/TokenServiceTest.java`, `service/TopicoServiceTest.java`, `service/RespostaServiceTest.java`
  - **Requisitos:** `RNF-003`, `RF-002`, `RF-003`, `RI-002`, `RI-003`
  - **Critério de conclusão:** Todos os testes unitários passam cobrindo fluxos positivos e negativos (50/50).

- [x] **Task 10: Implementar e expandir testes de integração (`MockMvc` + H2 MySQL + Flyway)**
  - **Arquivos:** `integration/AuthAndSecurityIntegrationTest.java`, `integration/TopicoAndRespostaIntegrationTest.java`
  - **Requisitos:** `RNF-003`, `RF-001` a `RF-005`, `RI-001` a `RI-005`
  - **Critério de conclusão:** `mvn test` executa 100% verde cobrindo:
    - Cadastro (`201`, BCrypt, sem `senha` no JSON), e-mail duplicado (`409`), validação/JSON inválido (`400`), login (`200`/`401`).
    - Tokens ausentes, malformados, expirados e de usuário desativado (`401`, nunca `500`).
    - Soft delete em `DELETE /usuarios/me` preservando tópicos/respostas no banco e invalidando login + JWT (`401`).
    - CRUD de tópicos com filtros `curso`/`ano`, duplicidade no `POST` e `PUT` (`409`) e anti-IDOR (`403`).
    - CRUD de respostas, bloqueio em tópico `FECHADO` (`409`), marcação de solução única (desmarcando a anterior automaticamente), anti-IDOR (`403`) e prevenção de resposta órfã (`404`).
    - OpenAPI `/v3/api-docs` acessível com `bearer-key`.

- [x] **Task 11: Empacotamento Docker e documentação operacional**
  - **Arquivos:** `Dockerfile` (multi-stage non-root), `.dockerignore`, `docker-compose.yml` (API + MySQL 8 com volume persistente e `healthcheck`), `README.md`
  - **Requisitos:** `RNF-004`, `RI-004`
  - **Critério de conclusão:** `Dockerfile` e `docker-compose.yml` validados sem segredos hardcoded e `mvn test` verde após todas as alterações.
