# Relatório de Sumário de Testes — Hotel Alura (`RS-HOTEL-ALURA-v1.0`)

- **ID do Sumário:** `RS-HOTEL-ALURA-v1.0`
- **Data:** `30/12/2026`
- **Itens Testados / Ambiente:**
  - **Backend (`hotel-alura/backend/`):** Java 25.0.5.1 (target Java 21), Spring Boot 3.5.3, Maven 3.10.2, Flyway `V1`..`V4`, H2 em modo MySQL (`application-test.properties`), JUnit 5 + Mockito + `MockMvc`.
  - **Frontend (`hotel-alura/frontend/`):** React 19 + TypeScript 5.8 + Vite 6 + Vitest 3 + React Testing Library + jsdom (Node.js v26.15.1).
  - **Infraestrutura (`hotel-alura/`):** `docker-compose.yml`, `.env.example`, Dockerfiles multi-stage *non-root* (`backend/Dockerfile`, `frontend/Dockerfile` com `nginx-unprivileged` + proxy `/api`).

## Resultados Consolidados por Suíte

| Suíte / Validação | Comando | Resultado | Detalhe |
|---|---|---|---|
| Backend (Unitários + Integração `MockMvc` + Flyway) | `mvn test` | **PASSOU** | `25/25` testes verdes (`0` falhas, `0` erros, `0` ignorados) |
| Frontend (Unitários + Componentes RTL) | `npm test` | **PASSOU** | `13/13` testes verdes em `5` arquivos (`0` falhas) |
| Frontend (TypeCheck + Production Bundle) | `npm run build` | **PASSOU** | `tsc -b` + `vite build` concluídos sem erros |
| Docker Compose + Variáveis Externalizadas | `docker compose --env-file .env.example config --quiet` | **PASSOU** | Exit code `0`, sem segredos hardcoded |

## Métricas da Iteração

| Indicador | Resultado | Meta de Referência | Status |
|---|---|---|---|
| Taxa de Finalização (`CTs executados / planejados`) | `100% (21/21 CTs)` | `>= 95%` | Aprovado |
| Cobertura de Requisitos (`RF`, `RNF`, `RI`) | `100% (13/13 requisitos)` | `100% RFs` | Aprovado |
| Total de Testes Automatizados Executados | `38/38 verdes (25 backend + 13 frontend)` | `100% passando` | Aprovado |
| Erros Reais de Produto na 1ª Execução | `0%` *(apenas 1 falso positivo de ambiente em Node 26 + 6 avisos estritos de `tsc` corrigidos)* | `<= 20%` | Aprovado |
| Falhas / Ajustes Corrigidos | `100%` | `>= 90%` | Aprovado |
| Taxa de Reabertura (Recorrência) | `0%` | `0%` | Aprovado |
| Defeitos Críticos / Alto Risco Abertos | `0` | `0` | Aprovado |

## Avaliação Final e Lições Aprendidas
- **Veredito Final:** **APROVADO PARA RELEASE / GIT PUSH** — todos os critérios de saída do [plano-de-teste.md](./plano-de-teste.md) foram atingidos com 100% de rastreabilidade.
- **Variações em relação ao Plano:** Nenhuma variação de escopo; todas as 13 tasks de `specs/hotel-alura/tasks.md` foram concluídas e verificadas.
- **Defeitos Remanescentes:** Nenhum.
- **Lições Aprendidas (Melhoria Contínua):**
  1. Em ambientes com **Node.js v26+**, o `globalThis.localStorage` experimental pode sobrescrever o `localStorage` do `jsdom` no Vitest; incluir um polyfill determinístico no `src/test/setup.ts` garante portabilidade entre versões do Node.
  2. Em projetos TypeScript com `tsconfig.json` estrito (`noUnusedLocals: true` e `types` explícito), incluir `"vite/client"` em `compilerOptions.types` previne falhas em `import.meta.env` no `tsc -b`.
  3. Usar `FROM DUAL` no `INSERT ... SELECT ... WHERE NOT EXISTS` da migration `V4` garante compatibilidade idempotente tanto no MySQL 8 quanto no H2 em modo MySQL.
