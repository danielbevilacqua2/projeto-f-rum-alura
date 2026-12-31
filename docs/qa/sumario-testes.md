# Relatório de Sumário de Testes (Encerramento) — FórumHub API

- **ID do Sumário:** `RS-FORUMHUB-v1.0`
- **Itens Testados / Ambiente:**
  - Módulos: `Auth`, `Usuario (Soft Delete)`, `Topico`, `Resposta (Solução Única & Tópico Fechado)`, `Security/JWT`, `GlobalExceptionHandler (RFC 7807)`, `OpenAPI/Swagger`, `Flyway (V1–V3)` e `Docker Compose`.
  - Ambiente: Windows 11, OpenJDK Temurin 25.0.5.1 LTS (target Java 21), Maven 3.10.2, Spring Boot 3.5.3, H2 2.3 (`MODE=MySQL`), Docker Compose v2.

## Métricas da Iteração
| Indicador | Resultado | Meta de Referência |
|---|---|---|
| Taxa de Finalização (`CTs executados / planejados`) | `100% (18/18 CTs · 21/21 testes JUnit)` | `>= 95%` |
| Cobertura de Requisitos (`RF`, `RNF`, `RI`) | `100% (14/14 requisitos rastreados)` | `100% RFs` |
| Erros na 1ª Execução | `11% (2 incidentes: INC-001 e INC-002)` | `<= 20%` |
| Falhas Corrigidas | `100% (2/2 incidentes fechados)` | `>= 90%` |
| Taxa de Reabertura (Recorrência) | `0%` | `0%` |

### Evidências de Execução Final
- **Suíte Maven (`mvn test`):** `Tests run: 21, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`
  - `TokenServiceTest`: 4/4 aprovados
  - `TopicoServiceTest`: 4/4 aprovados
  - `RespostaServiceTest`: 4/4 aprovados
  - `AuthAndSecurityIntegrationTest`: 7/7 aprovados
  - `TopicoAndRespostaIntegrationTest`: 2/2 cenários ponta a ponta aprovados
- **Validação Docker (`docker compose --env-file .env.example config --quiet`):** `DOCKER_COMPOSE_VALID` (exit code `0`).

## Avaliação Final e Lições Aprendidas
- **Variações em relação ao Plano:** Foram incorporadas formalmente às specs e ao código as 5 definições confirmadas antes do congelamento de `design.md` (proteção JWT em todas as rotas `GET`, *soft delete* de usuário com `ativo = false`, solução única por tópico, bloqueio `409` em tópico `FECHADO` e duplicidade na camada de serviço).
- **Defeitos Remanescentes:** Nenhum (`0` defeitos abertos).
- **Lições Aprendidas (Melhoria Contínua):**
  1. No Spring Boot 3.5 com `spring.mvc.problemdetails.enabled=true`, anotar `@RestControllerAdvice` com `@Order(Ordered.HIGHEST_PRECEDENCE)` garante que o contrato customizado de validação (`errors[]`) sempre prevaleça sobre o handler padrão do framework.
  2. Habilitar `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)` elimina avisos de serialização instável de `PageImpl` e estabiliza o contrato JSON paginado.
  3. Em projetos Windows cujo diretório local contém espaços, configurar `spring.flyway.locations=filesystem:src/main/resources/db/migration` exclusivamente no perfil `test` evita falhas do `ClassPathResource` do Flyway 11 sem impactar o empacotamento JAR/Docker (`classpath:db/migration`).
