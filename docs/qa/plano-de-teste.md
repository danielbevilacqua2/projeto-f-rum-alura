# Plano de Teste — FórumHub API

- **ID do Plano:** `PT-FORUMHUB-v1.0`
- **Versão da Spec (`requirements.md` / `design.md`):** `specs/forum-hub/requirements.md` e `specs/forum-hub/design.md` (v1.0)
- **Objetivo:** Validar a aderência completa da API REST FórumHub (Spring Boot 3.5.3 / Java 21+) aos requisitos funcionais (`RF-001` a `RF-005`), não funcionais (`RNF-001` a `RNF-004`) e requisitos inversos (`RI-001` a `RI-005`).

## Escopo
- **Recursos a Serem Testados:**
  - `RF-001`: Cadastro público (`POST /auth/register`) com BCrypt e normalização de e-mail, duplicidade (`409`) e login JWT (`POST /auth/login`).
  - `RF-002`: CRUD de tópicos autenticado, paginação (`dataCriacao DESC`), filtros `curso` e `ano`, duplicidade *case-insensitive* + `trim` no `POST` e `PUT` (`409`) e controle de autoria (`403`).
  - `RF-003`: CRUD de respostas vinculadas a tópico/autor, bloqueio em tópico `FECHADO` (`409`), solução única por tópico (`PATCH /respostas/{id}/solucao`) e controle de autoria (`403`).
  - `RF-004`: Gestão do perfil (`GET/PUT/DELETE /usuarios/me`), atualização de senha com BCrypt e *soft delete* (`ativo = false`) preservando histórico e invalidando login/JWT (`401`).
  - `RF-005`: Tratamento global RFC 7807 (`ProblemDetail`) para `400/401/403/404/409/500` e documentação OpenAPI (`/v3/api-docs` + `bearer-key`).
  - `RNF-001` a `RNF-004`: Arquitetura limpa, migrations Flyway (`V1`–`V3`), suíte automatizada 50/50, zero segredos hardcoded e validação `docker compose config`.
  - `RI-001` a `RI-005`: Zero exposição de senha/hash, zero `500`/NPE em token inválido/expirado/usuário inativo, zero IDOR, zero vazamento de segredos e zero resposta órfã.
- **Recursos a Não Serem Testados (com justificativa):**
  - Testes de carga/estresse (JMeter/k6): fora do escopo desta versão (não há RNF de alta concorrência).
  - Frontend web, OAuth e envio de e-mails: explicitamente fora de escopo em `requirements.md`.

## Estratégia e Níveis
| Nível / Tipo | Técnica | Ferramenta | Critério de Cobertura |
|---|---|---|---|
| Unidade | Caixa Branca | JUnit 5 + Mockito | Ramos críticos, duplicidade, tópico fechado, solução única, anti-IDOR e JWT |
| Integração | Caixa Cinza | Spring Boot Test + `MockMvc` + H2 (`MODE=MySQL`) + Flyway | 100% dos endpoints, contratos HTTP/JSON, `ProblemDetail` e schema real |
| Funcional / Requisitos | Caixa Preta (50/50) | `MockMvc` automatizado | 100% dos `RF-001`..`RF-005` e `RI-001`..`RI-005` |
| Regressão / Fumaça | Automatizada | `mvn test` + `docker compose config` | 100% de passagem sem quebra |
| Não Funcional | Segurança / Infra | Inspeção estática + `docker compose --env-file .env.example config` | Zero segredos hardcoded, non-root Dockerfile, healthchecks |

## Critérios de Controle
- **Entrada:** Specs aprovadas (`requirements.md`, `design.md`, `tasks.md`), ambiente JDK 25 + Maven 3.10.2 pronto.
- **Saída (Conclusão):** 100% dos CTs executados e aprovados, 0 defeitos `Críticos` ou `Alto Risco` abertos, `mvn test` e `docker compose config` verdes.
- **Suspensão:** Build quebrada ou falha bloqueadora no carregamento do contexto Spring / Flyway.
- **Retomada:** Correção aplicada + reexecução completa de `mvn test`.

## Ambiente, Massa de Dados e Riscos
- **Ambiente:** Windows 11, OpenJDK Temurin 25.0.5.1 LTS (bytecode target Java 21), Apache Maven 3.10.2, Spring Boot 3.5.3, H2 2.3 em `MODE=MySQL` com Flyway no perfil `test`, Docker Compose v2.
- **Massa de Dados:** Usuários ativos e desativados (*soft delete*), e-mails com maiúsculas/espaços, senhas válidas e curtas (<8 chars), tópicos `ABERTO`/`RESPONDIDO`/`FECHADO`, tópicos duplicados, múltiplas respostas e tokens válidos, malformados, expirados e de usuário inativo.
- **Riscos e Contingências:** Diferença de classpath com espaços no Windows para Flyway -> mitigado no perfil `test` com `filesystem:src/main/resources/db/migration` (mantendo `classpath:db/migration` em produção/Docker).
