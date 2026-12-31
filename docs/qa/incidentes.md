# Relatório de Incidentes (Defeitos / Bugs) — FórumHub API

| ID | CT / Requisito | Versão / Commit | Severidade | Prioridade | Status | Resumo |
|---|---|---|---|---|---|---|
| `INC-001` | `CT-001`..`CT-017` / `RNF-002` | `v1.0-dev` | `Alto Risco` | `Alta` | `Fechado` | Flyway 11 falhou ao ler `classpath:db/migration` no Windows quando o caminho do workspace contém espaços |
| `INC-002` | `CT-003` / `RF-005` | `v1.0-dev` | `Médio` | `Alta` | `Fechado` | `ProblemDetailsExceptionHandler` padrão do Spring Boot 3.5 sobrescreveu `GlobalExceptionHandler` em erros `400` de validação, omitindo o array `errors` |

---

## Detalhamento do Incidente (`INC-001`)
- **Passos para Reprodução:**
  1. Executar `mvn test` em diretório Windows contendo espaços no caminho (`Projetos Alura Challenges Oracle 2024`) com `spring.flyway.locations=classpath:db/migration` em `application-test.properties`.
- **Dados de Entrada:** Perfil `test` com H2 em `MODE=MySQL`.
- **Resultado Esperado:** Flyway valida e aplica `V1`, `V2` e `V3` corretamente na inicialização do contexto de teste.
- **Resultado Obtido:** `org.flywaydb.core.api.FlywayException: Unable to obtain inputstream for resource: db/migration/V1__create-table-usuarios.sql`.
- **Evidência:** `target/surefire-reports/br.com.bevilacqua.forumhub.integration.AuthAndSecurityIntegrationTest.txt` (1ª execução).
- **Reteste / Regressão:** Corrigido em `src/test/resources/application-test.properties` com `spring.flyway.locations=filesystem:src/main/resources/db/migration` (mantendo `classpath:db/migration` no `application.properties` de produção/Docker). Retestado com `mvn test` — **21/21 testes aprovados**.

---

## Detalhamento do Incidente (`INC-002`)
- **Passos para Reprodução:**
  1. Enviar `POST /auth/register` com payload inválido (`nome: ""`, `email: "email-invalido"`, `senha: "123"`).
- **Dados de Entrada:** `{"nome":"","email":"email-invalido","senha":"123"}`.
- **Resultado Esperado:** `400 Bad Request` em `ProblemDetail` contendo a lista detalhada `errors: [{campo, mensagem}]`.
- **Resultado Obtido:** `{"type":"about:blank","title":"Bad Request","status":400,"detail":"Invalid request content.","instance":"/auth/register"}` sem o campo `errors`.
- **Evidência:** Falha no `AuthAndSecurityIntegrationTest.deveRetornar400ParaDadosInvalidosEJsonMalformado` (`No value at JSON path "$.errors"`).
- **Reteste / Regressão:** Adicionado `@Order(Ordered.HIGHEST_PRECEDENCE)` em `GlobalExceptionHandler.java`. Retestado com `mvn test` — **21/21 testes aprovados** sem regressão.
