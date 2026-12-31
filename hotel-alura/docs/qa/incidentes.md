# Relatório de Incidentes — Hotel Alura

| ID | CT / Requisito | Versão / Commit | Severidade | Prioridade | Status | Resumo |
|---|---|---|---|---|---|---|
| `INC-001` | `CT-018`, `CT-019` / `RNF-003` | `v1.0` (pré-commit) | `Médio` *(Falso Positivo de Ambiente)* | `Alta` | `Fechado` | `localStorage` indefinido no Vitest sob Node.js v26 sem `--localstorage-file` |

## Detalhamento do Incidente (`INC-001`)
- **Classificação QA:** Falso positivo de ambiente (nenhum defeito no código de produção; incompatibilidade da flag experimental `localStorage` do Node.js v26 com o `jsdom` no Vitest).
- **Passos para Reprodução:**
  1. Executar `npm test` em `hotel-alura/frontend/` usando Node.js v26.15.1.
  2. Observar falha nos testes `LoginPage.test.tsx` e `UsuariosPage.test.tsx` ao invocar `localStorage.clear()`.
- **Resultado Esperado:** `localStorage` disponível em memória durante os testes de componentes no `jsdom`.
- **Resultado Obtido:** `TypeError: Cannot read properties of undefined (reading 'clear')` com `ExperimentalWarning: localStorage is not available because --localstorage-file was not provided`.
- **Correção Aplicada:** Adicionado polyfill determinístico de `Storage` em memória em `hotel-alura/frontend/src/test/setup.ts` quando `globalThis.localStorage` não estiver disponível.
- **Reteste / Regressão:** Reexecutada toda a suíte `npm test` (13/13 testes passando) + `npm run build` (`tsc -b && vite build`) com 0 falhas.

> **Defeitos reais de produto abertos:** `0` (`0 Críticos`, `0 Alto Risco`, `0 Médios`).
