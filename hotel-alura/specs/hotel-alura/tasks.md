# Plano de Implementação (Tasks) — Hotel Alura

Cada tarefa abaixo é sequencial, rastreável aos requisitos em `specs/hotel-alura/requirements.md` e ao design em `specs/hotel-alura/design.md`, e possui critério objetivo de verificação.

---

## Fase 1 — Fundação do Backend, Migrations Flyway e Segurança JWT

- [x] **Task 1: Estruturar projeto Maven (`hotel-alura/backend/`) e higiene de segredos**
  - **Arquivos:** `hotel-alura/backend/pom.xml`, `hotel-alura/backend/src/main/java/br/com/bevilacqua/hotelalura/HotelAluraApplication.java`, `hotel-alura/backend/src/main/resources/application.properties`, `hotel-alura/backend/src/test/resources/application-test.properties`, `hotel-alura/.env.example`, `hotel-alura/.gitignore`
  - **Requisitos:** `RNF-001`, `RNF-004`, `RI-005`
  - **Critério de conclusão:** `mvn test-compile` em `hotel-alura/backend/` conclui sem erros e não há nenhuma credencial ou segredo hardcoded em `application.properties`.

- [x] **Task 2: Criar migrations Flyway (`V1` a `V4`) com schema relacional e seed do gerente**
  - **Arquivos:** `hotel-alura/backend/src/main/resources/db/migration/V1__create-table-usuarios.sql`, `V2__create-table-hospedes.sql`, `V3__create-table-reservas.sql`, `V4__seed-usuario-gerente.sql`
  - **Requisitos:** `RNF-002`, `RF-001`, `RF-002`, `RF-003`, `RI-001`
  - **Critério de conclusão:** Flyway aplica `V1`..`V4` no H2 (modo MySQL) sem erros, `V4` contém apenas hash BCrypt válido (zero senha em texto puro) e Hibernate `ddl-auto=validate` valida o schema.

- [x] **Task 3: Implementar entidades JPA, Enums, DTOs `record`, `CalculadoraDiarias` e Repositories**
  - **Arquivos:** `domain/usuario/*` (`Usuario`, `Role`, `LoginRequest`, `AuthResponse`, `UsuarioResumo`, `CriarUsuarioRequest`, `AtualizarStatusUsuarioRequest`, `UsuarioResponse`), `domain/hospede/*` (`Hospede`, `HospedeRequest`, `HospedeResponse`), `domain/reserva/*` (`Reserva`, `FormaPagamento`, `ReservaRequest`, `ReservaResponse`, `CalculadoraDiarias`), `repository/UsuarioRepository.java`, `repository/HospedeRepository.java`, `repository/ReservaRepository.java`
  - **Requisitos:** `RF-001`, `RF-002`, `RF-003`, `RF-004`, `RNF-001`, `RI-001`, `RI-003`, `RI-004`
  - **Critério de conclusão:** Compilação limpa, queries 100% parametrizadas via JPA/JPQL (hóspedes listados independentemente de terem reservas) e nenhum DTO de resposta expõe `senha`.

- [x] **Task 4: Implementar segurança Stateless JWT + BCrypt, RBAC (`GERENTE`/`FUNCIONARIO`), `GlobalExceptionHandler` (RFC 7807) e OpenAPI**
  - **Arquivos:** `infra/security/TokenService.java`, `CustomUserDetailsService.java`, `SecurityFilter.java`, `RestAuthenticationEntryPoint.java`, `RestAccessDeniedHandler.java`, `SecurityConfigurations.java`, `infra/exception/GlobalExceptionHandler.java`, `ResourceNotFoundException.java`, `ConflictException.java`, `BusinessRuleException.java`, `infra/springdoc/SpringDocConfigurations.java`
  - **Requisitos:** `RF-001`, `RNF-001`, `RI-001`, `RI-002`
  - **Critério de conclusão:** `TokenService` gera e valida JWT com claims `id`, `nome` e `role`; usuários inativos recebem `401`; erros retornam `application/problem+json` (RFC 7807); `/v3/api-docs` expõe `bearer-key`.

---

## Fase 2 — Serviços e Controllers REST do Backend

- [x] **Task 5: Implementar `AuthService`, `AuthController`, `UsuarioService` e `UsuarioController`**
  - **Arquivos:** `service/AuthService.java`, `controller/AuthController.java`, `service/UsuarioService.java`, `controller/UsuarioController.java`
  - **Requisitos:** `RF-001`, `RI-001`, `RI-002`
  - **Critério de conclusão:** `POST /api/auth/login` retorna JWT com `id`, `nome` e `role`; `GET /api/auth/me` retorna o usuário autenticado; `/api/usuarios` permite listar, criar (`201`) e ativar/desativar (`200`) apenas para `GERENTE` (`403` para `FUNCIONARIO`, `400` em autodesativação, `409` em e-mail duplicado).

- [x] **Task 6: Implementar `HospedeService` e `HospedeController`**
  - **Arquivos:** `service/HospedeService.java`, `controller/HospedeController.java`
  - **Requisitos:** `RF-002`, `RF-004`, `RI-003`
  - **Critério de conclusão:** CRUD completo em `/api/hospedes` vinculando `usuarioId` do JWT; `GET /api/hospedes?termo=` lista todos (inclusive sem reserva) ou filtra por sobrenome parcial *case-insensitive*; `DELETE /api/hospedes/{id}` retorna `409 Conflict` se houver reservas vinculadas.

- [x] **Task 7: Implementar `ReservaService` e `ReservaController` com cálculo automático e busca unificada**
  - **Arquivos:** `service/ReservaService.java`, `controller/ReservaController.java`
  - **Requisitos:** `RF-003`, `RF-004`, `RI-003`, `RI-004`
  - **Critério de conclusão:** `POST`/`PUT /api/reservas` calcula `valorTotal` em `BigDecimal`, gera `numeroReserva` numérico único na criação, valida `dataSaida > dataEntrada` e `valorDiaria > 0` (`400`), vincula `usuarioId` do JWT; `GET /api/reservas?termo=` suporta listagem geral, filtro numérico por `numeroReserva`/ID e filtro textual por sobrenome parcial.

---

## Fase 3 — Testes Automatizados do Backend (Regra 50/50)

- [x] **Task 8: Implementar testes unitários do backend (JUnit 5 + Mockito)**
  - **Arquivos:** `domain/reserva/CalculadoraDiariasTest.java`, `infra/security/TokenServiceTest.java`, `service/UsuarioServiceTest.java`, `service/HospedeServiceTest.java`, `service/ReservaServiceTest.java`
  - **Requisitos:** `RNF-003`, `RF-001` a `RF-004`, `RI-001`, `RI-004`
  - **Critério de conclusão:** Testes unitários verdes cobrindo cálculo de diárias com `BigDecimal`, datas iguais/invertidas, diária zero/negativa, geração/expiração de JWT, autodesativação e bloqueio de exclusão de hóspede com reserva.

- [x] **Task 9: Implementar testes de integração do backend (`MockMvc` + H2 modo MySQL + Flyway)**
  - **Arquivos:** `integration/AuthAndUsuariosIntegrationTest.java`, `integration/HospedesAndReservasIntegrationTest.java`
  - **Requisitos:** `RNF-003`, `RF-001` a `RF-004`, `RI-001` a `RI-004`
  - **Critério de conclusão:** `mvn test` em `hotel-alura/backend/` executa 100% verde cobrindo:
    - Login do gerente seed (`200`), senha errada (`401`), ausência de `senha` no JSON.
    - `GERENTE` criando/listando/desativando usuário (`201`/`200`), usuário desativado bloqueado (`401`), `FUNCIONARIO` bloqueado em `/api/usuarios` (`403`).
    - CRUD de hóspedes, listagem incluindo hóspede sem reserva, exclusão bloqueada com reserva vinculada (`409`).
    - CRUD de reservas, cálculo `10/05`–`13/05` × `250.00` = `750.00` (`201`), recálculo no `PUT`, datas inválidas e `valorDiaria <= 0` (`400`).
    - Busca por sobrenome parcial (*case-insensitive*), busca numérica por `numeroReserva` e OpenAPI `/v3/api-docs`.

---

## Fase 4 — Frontend Web (React 19 + TypeScript + Vite) e Testes

- [x] **Task 10: Inicializar projeto Frontend (`hotel-alura/frontend/`), tipos, cliente HTTP e `AuthContext`**
  - **Arquivos:** `hotel-alura/frontend/package.json`, `tsconfig.json`, `vite.config.ts`, `index.html`, `src/types/*`, `src/services/*`, `src/context/AuthContext.tsx`, `src/utils/formatters.ts`, `src/components/Layout.tsx`, `ProtectedRoute.tsx`, `RoleGuard.tsx`, `ConfirmDialog.tsx`
  - **Requisitos:** `RNF-001`, `RF-001`
  - **Critério de conclusão:** Build TypeScript (`npm run build`) sem erros; cabeçalho exibe nome e cargo (`GERENTE`/`FUNCIONARIO`) + logout; `RoleGuard` protege `/usuarios`.

- [x] **Task 11: Implementar páginas de Login, Dashboard, Usuários (somente GERENTE), Hóspedes, Reservas e Busca Unificada**
  - **Arquivos:** `src/pages/LoginPage.tsx`, `DashboardPage.tsx`, `UsuariosPage.tsx`, `HospedesPage.tsx`, `ReservasPage.tsx`, `BuscaPage.tsx`, `src/App.tsx`, `src/index.css`
  - **Requisitos:** `RF-001`, `RF-002`, `RF-003`, `RF-004`, `RNF-001`
  - **Critério de conclusão:** Todas as telas funcionais e responsivas: máscara de telefone, seletor de hóspede por `#id — Nome Completo`, prévia BRL em tempo real na reserva, abas Reservas/Hóspedes na busca com editar/excluir e tratamento amigável de erros `ProblemDetail` (`400`/`401`/`403`/`409`).

- [x] **Task 12: Implementar testes automatizados do frontend (Vitest + Testing Library — Regra 50/50)**
  - **Arquivos:** `src/utils/formatters.test.ts`, `src/pages/LoginPage.test.tsx`, `src/pages/ReservasPage.test.tsx`, `src/pages/BuscaPage.test.tsx`, `src/pages/UsuariosPage.test.tsx`
  - **Requisitos:** `RNF-003`, `RF-001` a `RF-004`, `RI-002`, `RI-004`
  - **Critério de conclusão:** `npm test` em `hotel-alura/frontend/` executa 100% verde cobrindo formatação/cálculo BRL, login válido/inválido, validação de datas na reserva, busca com abas + erro `409` na exclusão e ocultação/bloqueio de gestão de usuários para `FUNCIONARIO`.

---

## Fase 5 — Empacotamento Docker, Documentação e Verificação Final

- [x] **Task 13: Criar Dockerfiles multi-stage non-root, `nginx.conf`, `docker-compose.yml` e `README.md`**
  - **Arquivos:** `hotel-alura/backend/Dockerfile`, `hotel-alura/backend/.dockerignore`, `hotel-alura/frontend/Dockerfile`, `hotel-alura/frontend/nginx.conf`, `hotel-alura/frontend/.dockerignore`, `hotel-alura/docker-compose.yml`, `hotel-alura/README.md`
  - **Requisitos:** `RNF-004`, `RI-005`
  - **Critério de conclusão:** Dockerfiles usam usuários *non-root* (`appuser` no backend e `nginxinc/nginx-unprivileged` no frontend com proxy `/api`), `docker-compose.yml` define volumes persistentes e `healthcheck`, zero segredos hardcoded no Git e todas as suítes (`mvn test` + `npm test` + `npm run build`) 100% verdes.
