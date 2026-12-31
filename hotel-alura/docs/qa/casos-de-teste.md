# Matriz de Rastreabilidade e Casos de Teste — Hotel Alura

## 1. Matriz de Rastreabilidade (100% de Cobertura)

| ID Requisito | Descrição Resumida | Fluxo / Camada | Casos de Teste Vinculados |
|---|---|---|---|
| `RF-001` | Login JWT + BCrypt, nome/cargo no cabeçalho, gestão de usuários somente `GERENTE`, ativar/desativar | Auth / Usuários / UI | `CT-001`, `CT-002`, `CT-003`, `CT-004`, `CT-005`, `CT-018`, `CT-019` |
| `RF-002` | CRUD completo de Hóspedes, vínculo `usuarioId`, bloqueio `409` ao excluir com reservas | Hóspedes / UI | `CT-006`, `CT-007`, `CT-008`, `CT-017` |
| `RF-003` | CRUD completo de Reservas, `numeroReserva` numérico único, cálculo/recálculo `BigDecimal` | Reservas / UI | `CT-009`, `CT-010`, `CT-011`, `CT-015`, `CT-016` |
| `RF-004` | Busca unificada (vazio lista todos inclusive sem reserva, numérico por `numeroReserva`, texto por sobrenome parcial) | Busca / UI | `CT-006`, `CT-012`, `CT-013`, `CT-017` |
| `RNF-001` | Stack Spring Boot 3.5 + React 19/TS/Vite, RFC 7807 `ProblemDetail`, OpenAPI `/v3/api-docs` | Infra / Build | `CT-005`, `CT-020` |
| `RNF-002` | Flyway `V1`..`V4` + `ddl-auto=validate` | Banco / Migrations | `CT-001`, `CT-006` |
| `RNF-003` | Testes 50/50 Backend (JUnit 5 + MockMvc) e Frontend (Vitest + RTL) | QA Automatizado | `CT-001` a `CT-019` |
| `RNF-004` | Dockerfiles multi-stage non-root, `docker-compose.yml` + `.env.example` + `.gitignore` | Infra / Docker | `CT-021` |
| `RI-001` *(Inverso)* | Zero senha em texto puro ou exposta em JSON | Segurança | `CT-001`, `CT-003` |
| `RI-002` *(Inverso)* | `FUNCIONARIO` nunca acessa `/api/usuarios` (`403`) | Segurança / RBAC | `CT-003`, `CT-019` |
| `RI-003` *(Inverso)* | Zero SQL Injection (100% JPA/JPQL parametrizado) | Segurança / Dados | `CT-014` |
| `RI-004` *(Inverso)* | Nunca aceitar `dataSaida <= dataEntrada` ou `valorDiaria <= 0` | Regras de Negócio | `CT-011`, `CT-015`, `CT-016` |
| `RI-005` *(Inverso)* | Zero segredos hardcoded no código ou `.env` versionado | Segurança / Git | `CT-021` |

---

## 2. Tabela de Casos de Teste (Regra 50/50: Positivos + Negativos/Inversos)

| ID | Requisito / Cenário | Pré-condições | Dados de Entrada | Procedimento / Teste Automatizado | Resultado Esperado | Status |
|---|---|---|---|---|---|---|
| `CT-001` | `RF-001`, `RNF-002`, `RI-001` — Login gerente seed | Migrations `V1`..`V4` aplicadas | `gerente@hotelalura.com` / `Gerente@2026` | `AuthAndUsuariosIntegrationTest.deveAutenticarGerenteSeedSemExporSenha` | HTTP `200`, JWT com `id`/`nome`/`role=GERENTE`, sem campo `senha` ou hash no JSON | `Aprovado` |
| `CT-002` | `RF-001` — Login inválido *(Negativo)* | Gerente seed existente | `gerente@hotelalura.com` / `SenhaErrada99` | `AuthAndUsuariosIntegrationTest.deveRejeitarLoginComSenhaIncorreta` | HTTP `401` em `application/problem+json` | `Aprovado` |
| `CT-003` | `RF-001`, `RI-002` — `GERENTE` cria usuário e `FUNCIONARIO` é bloqueado *(Positivo + Inverso)* | Gerente autenticado | Novo `FUNCIONARIO` (`lucas@hotelalura.com`) | `AuthAndUsuariosIntegrationTest.devePermitirGerenteCriarFuncionarioEBloquearFuncionarioCom403` | `GERENTE` recebe `201`; `FUNCIONARIO` recebe `403` em `POST`/`GET /api/usuarios` | `Aprovado` |
| `CT-004` | `RF-001` — Desativação de usuário e bloqueio de autodesativação *(Positivo + Negativo)* | Gerente + funcionário ativos | `PATCH /api/usuarios/{id}/status {ativo:false}` | `AuthAndUsuariosIntegrationTest.deveBloquearUsuarioDesativadoCom401` + `UsuarioServiceTest` | Inativo recebe `401` com token antigo e no login; autodesativação lança `BusinessRuleException` | `Aprovado` |
| `CT-005` | `RNF-001` — Rotas sem/com token inválido e OpenAPI *(Negativo + Positivo)* | API iniciada | Sem header / `Bearer token-invalido` / `GET /v3/api-docs` | `AuthAndUsuariosIntegrationTest.deveRetornar401SemTokenEExporOpenApi` + `TokenServiceTest` | `401 ProblemDetail` (nunca `500`); `/v3/api-docs` `200` contendo `bearer-key` | `Aprovado` |
| `CT-006` | `RF-002`, `RF-004` — Cadastro de hóspedes e listagem completa sem `INNER JOIN` | Usuário autenticado | 2 hóspedes (1 com reserva, 1 sem reserva) | `HospedesAndReservasIntegrationTest.deveExecutarFluxoCompletoHospedeReservaBuscaEBloqueio409` | HTTP `201` e `GET /api/hospedes` lista ambos (inclusive `totalReservas = 0`) | `Aprovado` |
| `CT-007` | `RF-002` — Bloqueio de exclusão de hóspede com reserva *(Negativo)* | Hóspede com 1 reserva | `DELETE /api/hospedes/{id}` | `HospedesAndReservasIntegrationTest` + `HospedeServiceTest.deveBloquearExclusaoQuandoHouverReservas` | HTTP `409 Conflict` em `ProblemDetail`, impedindo órfãos | `Aprovado` |
| `CT-008` | `RF-002` — Exclusão de hóspede após remover reserva e ID inexistente *(Positivo + Negativo)* | Reserva excluída / ID `999` | `DELETE /api/hospedes/{id}` | `HospedesAndReservasIntegrationTest` + `HospedeServiceTest` | `204 No Content` após remover reserva; `ResourceNotFoundException` (`404`) para ID inexistente | `Aprovado` |
| `CT-009` | `RF-003` — Cálculo automático de diárias em `BigDecimal` | Hóspede cadastrado | `10/05` a `13/05`, diária `250.00` (e teste com `319.95`) | `CalculadoraDiariasTest` + `ReservaServiceTest` + `HospedesAndReservasIntegrationTest` | `quantidadeDiarias = 3`, `valorTotal = 750.00`, `numeroReserva` numérico de 10 dígitos (`^\d{10}$`), `201 Created` | `Aprovado` |
| `CT-010` | `RF-003` — Recálculo de `valorTotal` no `PUT` mantendo `numeroReserva` | Reserva criada | Alteração para `10/05`–`15/05`, diária `300.00` | `HospedesAndReservasIntegrationTest` | `200 OK`, `valorTotal = 1500.00`, `numeroReserva` inalterado | `Aprovado` |
| `CT-011` | `RF-003`, `RI-004` — Datas iguais/invertidas e diária zero/negativa *(Inverso)* | Hóspede cadastrado | `dataSaida <= dataEntrada`; `valorDiaria = 0` e `-50.00` | `CalculadoraDiariasTest` + `HospedesAndReservasIntegrationTest.deveRejeitarDatasInvalidasValorNegativoETolerarEntradaSQLi` | HTTP `400 Bad Request` em `ProblemDetail` | `Aprovado` |
| `CT-012` | `RF-004` — Busca numérica por `numeroReserva` | Reserva criada | `GET /api/reservas?termo=<numeroReserva>` | `HospedesAndReservasIntegrationTest` | Retorna exatamente a reserva correspondente | `Aprovado` |
| `CT-013` | `RF-004` — Busca textual por sobrenome parcial *case-insensitive* | Hóspedes `Mendes` e `Bevilacqua` | `termo=mend` em reservas; `termo=bevil` em hóspedes | `HospedesAndReservasIntegrationTest` | Filtra corretamente ignorando maiúsculas/minúsculas | `Aprovado` |
| `CT-014` | `RI-003` — Resistência a SQL Injection na busca *(Inverso)* | Hóspedes cadastrados | `GET /api/hospedes?termo=' OR '1'='1` | `HospedesAndReservasIntegrationTest.deveRejeitarDatasInvalidasValorNegativoETolerarEntradaSQLi` | HTTP `200 []` (tratado como parâmetro literal, sem vazamento) | `Aprovado` |
| `CT-015` | `RF-003`, `RI-004` — Formatação BRL, máscara telefone e cálculo prévio (Frontend) | Ambiente Vitest | `750`, `2026-05-10`..`13`, datas invertidas, diária `<= 0` | `formatters.test.ts` (5 testes) | Formatação BRL/telefone corretas; retorna `null` para datas/diárias inválidas | `Aprovado` |
| `CT-016` | `RF-003`, `RI-004` — Formulário de Reservas (Frontend: válido e data invertida) | Hóspede mockado `#10 — Carla Mendes` | Datas válidas e datas invertidas | `ReservasPage.test.tsx` (2 testes) | Exibe `#10 — Carla Mendes`, prévia `750,00` e bloqueia envio quando `dataSaida <= dataEntrada` | `Aprovado` |
| `CT-017` | `RF-004`, `RF-002` — Busca Unificada com abas e alerta `409` (Frontend) | Reservas e hóspedes mockados | Alternância de abas + exclusão com `409 Conflict` | `BuscaPage.test.tsx` (2 testes) | Lista hóspede sem reserva na aba Hóspedes e exibe alerta claro ao receber `409` | `Aprovado` |
| `CT-018` | `RF-001` — Login válido e erro `401` (Frontend) | `LoginPage` + `AuthProvider` | Credenciais válidas e inválidas (`401`) | `LoginPage.test.tsx` (2 testes) | Armazena JWT no sucesso e exibe alerta `ProblemDetail` no `401` | `Aprovado` |
| `CT-019` | `RF-001`, `RI-002` — Cabeçalho nome/cargo e `RoleGuard` em `/usuarios` (Frontend) | Sessão `FUNCIONARIO` e `GERENTE` | Navegação direta para `/usuarios` | `UsuariosPage.test.tsx` (2 testes) | `FUNCIONARIO` redirecionado para `/` sem link Usuários; `GERENTE` acessa com botão de autodesativação desabilitado | `Aprovado` |
| `CT-020` | `RNF-001` — Build de produção TypeScript + Vite | Dependências instaladas | `npm run build` (`tsc -b && vite build`) | Execução no terminal em `hotel-alura/frontend/` | Compilação limpa sem erros de tipo e bundle `dist/` gerado | `Aprovado` |
| `CT-021` | `RNF-004`, `RI-005` — Validação `docker-compose.yml` e higiene de segredos | `docker-compose.yml` + `.env.example` | `docker compose --env-file .env.example config --quiet` | Validação CLI Docker + revisão estática | Exit code `0`, Dockerfiles *non-root*, zero segredos hardcoded e `.env` no `.gitignore` | `Aprovado` |
