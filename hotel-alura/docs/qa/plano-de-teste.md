# Plano de Teste — Hotel Alura (`PT-HOTEL-ALURA-v1.0`)

- **ID do Plano:** `PT-HOTEL-ALURA-v1.0`
- **Versão da Spec (`requirements.md` / `design.md`):** `v1.0` (`specs/hotel-alura/requirements.md`, `specs/hotel-alura/design.md`, `specs/hotel-alura/tasks.md`)
- **Objetivo:** Validar a aderência completa da plataforma Full-Stack **Hotel Alura** (API REST Spring Boot 3 + Frontend React 19/Vite + MySQL 8/Flyway + Docker) aos requisitos funcionais (`RF-001` a `RF-004`), não funcionais (`RNF-001` a `RNF-004`) e requisitos inversos (`RI-001` a `RI-005`).

## Escopo
- **Recursos a Serem Testados:**
  - `RF-001`: Autenticação JWT + BCrypt, seed gerente `V4`, exibição de nome/cargo no cabeçalho, gestão de usuários restrita a `GERENTE` (listar, criar e ativar/desativar), bloqueio `403` para `FUNCIONARIO` e `401` para usuários inativos.
  - `RF-002`: CRUD completo de Hóspedes, vínculo automático com `usuarioId` do JWT e bloqueio `409 Conflict` na exclusão quando houver reservas vinculadas.
  - `RF-003`: CRUD completo de Reservas, geração automática de `numeroReserva` numérico único, seleção de hóspede por `#id — Nome Completo`, cálculo e recálculo de `valorTotal` com `BigDecimal` (`dias × valorDiaria`, padrão `R$ 250,00`).
  - `RF-004`: Busca unificada com abas Reservas e Hóspedes, listagem completa quando vazio (incluindo hóspedes sem reserva), busca numérica por `numeroReserva`/ID e busca textual por sobrenome parcial *case-insensitive*, com editar e excluir em ambas as abas.
  - `RNF-001` a `RNF-004`: Stack Spring Boot 3.5 + Java 21/25 + React 19/TS/Vite, Flyway `V1`..`V4` + `ddl-auto=validate`, RFC 7807 (`ProblemDetail`), OpenAPI `/v3/api-docs`, testes 50/50 e Docker Compose + Dockerfiles *non-root*.
  - `RI-001` a `RI-005`: Zero senha em texto puro/JSON, zero escalada de privilégio, zero SQL Injection, zero data inválida (`dataSaida <= dataEntrada`) ou diária `<= 0`, zero segredos hardcoded no Git.
- **Recursos a Não Serem Testados (com justificativa):**
  - Gateway de pagamento, nota fiscal, gestão de quartos por número/andar e OAuth: explicitamente fora de escopo na v1.0.
  - Teste de carga em alta concorrência (JMeter): não há RNF de SLA de throughput nesta entrega.

## Estratégia e Níveis
| Nível / Tipo | Técnica | Ferramenta | Critério de Cobertura |
|---|---|---|---|
| Unidade (Backend) | Caixa Branca + Valor Limite | JUnit 5 + Mockito | `CalculadoraDiarias`, `TokenService`, `UsuarioService`, `HospedeService`, `ReservaService` |
| Integração (Backend) | Caixa Cinza (HTTP -> Security -> JPA -> H2 MySQL + Flyway) | Spring Boot Test + `MockMvc` | 100% dos endpoints, RBAC, RFC 7807, Flyway `V1`..`V4` e OpenAPI |
| Unidade & Componentes (Frontend) | Caixa Preta (50/50) | Vitest + React Testing Library + jsdom | Formatação/cálculo BRL, Login, Reservas, Busca com abas e `RoleGuard` |
| Build & Empacotamento | Fumaça / Validação Estática | `tsc -b`, `vite build`, `docker compose config` | Build TypeScript/Vite limpo e `docker-compose.yml` válido sem segredos hardcoded |

## Critérios de Controle
- **Entrada:** Specs aprovadas (`requirements.md`, `design.md`, `tasks.md`), ambiente isolado (H2 modo MySQL para backend; jsdom para frontend).
- **Saída (Conclusão):** 100% dos CTs executados com sucesso, 0 defeitos `Críticos` ou `Alto Risco` abertos, build frontend verde e `docker compose config` válido.
- **Suspensão:** Falha de compilação, quebra de migration Flyway ou falha crítica de segurança (ex.: `FUNCIONARIO` conseguindo criar usuário).
- **Retomada:** Correção aplicada + reexecução completa de regressão (`mvn test`, `npm test`, `npm run build`).

## Ambiente, Massa de Dados e Riscos
- **Ambiente:** Windows 11, OpenJDK 25.0.5.1 (target Java 21), Maven 3.10.2, Node.js v26.15.1, npm 11.21.3, Docker 29.10.2, H2 em modo MySQL (`application-test.properties`).
- **Massa de Dados:** Usuário gerente seed (`V4`), funcionários criados dinamicamente, hóspedes com e sem reserva, reservas com 1 a 5 diárias, valores decimais com centavos, datas iguais/invertidas, diárias `0` e negativas, e payload simulado de SQL Injection (`' OR '1'='1`).
- **Riscos e Contingências:** Diferenças sutis entre H2 (modo MySQL) e MySQL 8 — mitigadas utilizando SQL padrão ANSI + `FROM DUAL` compatível com ambos e `hibernate.ddl-auto=validate`.
