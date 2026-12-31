# Design Técnico — FórumHub API

## 1. Arquitetura do Módulo

A aplicação segue arquitetura em camadas limpa (Clean Layered Architecture) com Spring Boot 3.5.x, Maven na raiz do repositório e pacote base `br.com.bevilacqua.forumhub`:

```text
br.com.bevilacqua.forumhub
├── ForumHubApplication.java               # Bootstrap + PageSerializationMode.VIA_DTO
├── controller/                            # Camada HTTP/REST (validação @Valid, status codes, OpenAPI)
│   ├── AuthController.java
│   ├── UsuarioController.java
│   ├── TopicoController.java
│   └── RespostaController.java
├── service/                               # Regras de negócio, transações, duplicidade, anti-IDOR
│   ├── AuthService.java
│   ├── UsuarioService.java
│   ├── TopicoService.java
│   └── RespostaService.java
├── domain/                                # Entidades JPA, Enums e DTOs imutáveis (Java record)
│   ├── usuario/                           # Usuario (UserDetails), RegistroRequest, LoginRequest, AuthResponse, UsuarioResponse, AtualizarUsuarioRequest
│   ├── topico/                            # Topico, StatusTopico, CriarTopicoRequest, AtualizarTopicoRequest, TopicoResumoResponse, TopicoDetalheResponse
│   └── resposta/                          # Resposta, CriarRespostaRequest, AtualizarRespostaRequest, RespostaResponse
├── repository/                            # Interfaces Spring Data JPA
│   ├── UsuarioRepository.java
│   ├── TopicoRepository.java
│   └── RespostaRepository.java
└── infra/
    ├── security/                          # SecurityConfigurations, SecurityFilter, TokenService, CustomUserDetailsService, EntryPoint/DeniedHandler
    ├── exception/                         # GlobalExceptionHandler (RFC 7807 ProblemDetail) + exceções de domínio
    └── springdoc/                         # SpringDocConfigurations (Info + Bearer JWT SecurityScheme)
```

### Responsabilidades por Camada
- **Controller:** Recebe DTOs `record` validados com Bean Validation (`@Valid`), extrai o usuário autenticado via `@AuthenticationPrincipal Usuario` (nunca via corpo da requisição), delega ao `Service` e devolve `ResponseEntity` com o HTTP status adequado (`200`, `201` + `Location`, `204`).
- **Service:** Orquestra regras de negócio transacionais (`@Transactional`), valida unicidade (*case-insensitive* + `trim`), verifica autoria (anti-IDOR), controla unicidade de solução por tópico, bloqueia respostas em tópicos `FECHADO` e aplica *soft delete* na conta do usuário.
- **Domain / Repository:** Encapsula invariantes de domínio nas entidades JPA (`normalizarEmail`, `desativar`, `pertenceA`, `marcarComoSolucao`, `estaFechado`) e queries otimizadas com `@EntityGraph` e projeção agregada de contagem de respostas (evitando problema N+1).
- **Infra:** Segurança stateless via JWT (`HMAC256`), tratamento centralizado de exceções em RFC 7807 (`ProblemDetail`) com `@Order(Ordered.HIGHEST_PRECEDENCE)` e documentação interativa OpenAPI 3.

---

## 2. Modelo de Dados e Migrations Flyway

### Diagrama Entidade-Relacionamento
- `usuarios` (1) ──< (N) `topicos` (`topicos.autor_id -> usuarios.id`)
- `usuarios` (1) ──< (N) `respostas` (`respostas.autor_id -> usuarios.id`)
- `topicos` (1) ──< (N) `respostas` (`respostas.topico_id -> topicos.id`, `ON DELETE CASCADE`)

### Schema e Constraints

#### `V1__create-table-usuarios.sql`
| Coluna | Tipo SQL | Constraints | Observações |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Identificador único |
| `nome` | `VARCHAR(120)` | `NOT NULL` | Nome de exibição |
| `email` | `VARCHAR(180)` | `NOT NULL`, `UNIQUE (uk_usuarios_email)` | Sempre armazenado em lowercase + trim |
| `senha` | `VARCHAR(255)` | `NOT NULL` | Hash BCrypt (`$2a$`/`$2b$`) |
| `ativo` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Suporte a *soft delete* (`RF-004`) |
| `data_criacao` | `DATETIME` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` | Data/hora de criação |

#### `V2__create-table-topicos.sql`
| Coluna | Tipo SQL | Constraints | Observações |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Identificador único |
| `titulo` | `VARCHAR(200)` | `NOT NULL` | Título da dúvida |
| `mensagem` | `TEXT` | `NOT NULL` | Corpo da dúvida (duplicidade validada no Service) |
| `curso` | `VARCHAR(120)` | `NOT NULL` | Indexado (`idx_topicos_curso`) |
| `status` | `VARCHAR(30)` | `NOT NULL` | `ABERTO`, `RESPONDIDO`, `FECHADO` |
| `data_criacao` | `DATETIME` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` | Indexado (`idx_topicos_data_criacao`) |
| `autor_id` | `BIGINT` | `NOT NULL`, `FK -> usuarios(id)` | Sem `ON DELETE CASCADE` para preservar histórico no *soft delete* |

#### `V3__create-table-respostas.sql`
| Coluna | Tipo SQL | Constraints | Observações |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Identificador único |
| `mensagem` | `TEXT` | `NOT NULL` | Conteúdo da resposta |
| `data_criacao` | `DATETIME` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` | Data/hora de criação |
| `solucao` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Máximo 1 `TRUE` por `topico_id` |
| `topico_id` | `BIGINT` | `NOT NULL`, `FK -> topicos(id) ON DELETE CASCADE` | Garante `RI-005` (zero resposta órfã) |
| `autor_id` | `BIGINT` | `NOT NULL`, `FK -> usuarios(id)` | Preserva autoria histórica |

---

## 3. Contratos e Interfaces de API

### Autenticação (Público)
| Método | Rota | Request DTO | Response DTO / Status |
|---|---|---|---|
| `POST` | `/auth/register` | `RegistroRequest(nome, email, senha>=8)` | `201 Created` `AuthResponse(usuario, token, tipo, expiraEm)` · `400` · `409` |
| `POST` | `/auth/login` | `LoginRequest(email, senha)` | `200 OK` `AuthResponse(usuario, token, tipo, expiraEm)` · `400` · `401` |

### Perfil do Usuário (JWT obrigatório)
| Método | Rota | Request DTO | Response DTO / Status |
|---|---|---|---|
| `GET` | `/usuarios/me` | — | `200 OK` `UsuarioResponse(id, nome, email, dataCriacao)` · `401` |
| `PUT` | `/usuarios/me` | `AtualizarUsuarioRequest(nome?, senha>=8?)` | `200 OK` `UsuarioResponse` · `400` · `401` |
| `DELETE` | `/usuarios/me` | — | `204 No Content` (*soft delete*: `ativo = false`) · `401` |

### Tópicos (JWT obrigatório em todas as rotas)
| Método | Rota | Query / Request DTO | Response DTO / Status |
|---|---|---|---|
| `POST` | `/topicos` | `CriarTopicoRequest(titulo, mensagem, curso)` | `201 Created` (`Location`) `TopicoDetalheResponse` · `400` · `401` · `409` |
| `GET` | `/topicos` | `?curso=&ano=&page=&size=&sort=` (padrão `dataCriacao,desc`) | `200 OK` `Page<TopicoResumoResponse>` (com `autorNome` e `totalRespostas`) · `401` |
| `GET` | `/topicos/{id}` | — | `200 OK` `TopicoDetalheResponse` · `401` · `404` |
| `PUT` | `/topicos/{id}` | `AtualizarTopicoRequest(titulo?, mensagem?, curso?, status?)` | `200 OK` `TopicoDetalheResponse` · `400` · `401` · `403` · `404` · `409` |
| `DELETE` | `/topicos/{id}` | — | `204 No Content` · `401` · `403` · `404` |

### Respostas (JWT obrigatório em todas as rotas)
| Método | Rota | Request DTO | Response DTO / Status |
|---|---|---|---|
| `POST` | `/topicos/{topicoId}/respostas` | `CriarRespostaRequest(mensagem)` | `201 Created` (`Location`) `RespostaResponse` · `400` · `401` · `404` · `409` (se tópico `FECHADO`) |
| `GET` | `/topicos/{topicoId}/respostas` | `?page=&size=&sort=` (padrão `dataCriacao,asc`) | `200 OK` `Page<RespostaResponse>` · `401` · `404` |
| `PUT` | `/respostas/{id}` | `AtualizarRespostaRequest(mensagem)` | `200 OK` `RespostaResponse` · `400` · `401` · `403` · `404` |
| `DELETE` | `/respostas/{id}` | — | `204 No Content` · `401` · `403` · `404` |
| `PATCH` | `/respostas/{id}/solucao` | — | `200 OK` `RespostaResponse(solucao=true)` (desmarca solução anterior e muda tópico para `RESPONDIDO`) · `401` · `403` · `404` |

---

## 4. Fluxos Críticos e Tratamento de Erros (RFC 7807)

### Fluxo de Autenticação, Soft Delete e Anti-NPE (`RI-002`)
1. `Usuario` implementa `UserDetails` com `isEnabled()` retornando `this.ativo`.
2. No `POST /auth/login`, o `AuthenticationManager` rejeita automaticamente usuários com `ativo = false` (`DisabledException`, subclasse de `AuthenticationException`), que o `GlobalExceptionHandler` converte em `401 Unauthorized` com mensagem genérica (`"Credenciais inválidas."`) — sem revelar se o e-mail existe ou está desativado.
3. No `SecurityFilter`, quando o header `Authorization: Bearer <token>` está presente:
   - Valida assinatura, issuer e expiração via `TokenService`.
   - Busca o usuário por `findByEmailAndAtivoTrue(subject)`.
   - Se o token estiver malformado, expirado, ou o usuário não existir / estiver inativo (`ativo = false`), limpa o `SecurityContextHolder`, registra o motivo seguro em atributo da request e delega para `RestAuthenticationEntryPoint`, que sempre responde `401 Unauthorized` em `application/problem+json` — **zero `500` e zero `NullPointerException`**.

### Fluxo de Solução Única por Tópico (`RF-003`)
1. `RespostaService.marcarComoSolucao(respostaId, usuario)`:
   - Carrega a resposta com `topico` e `topico.autor` (`404` se não existir).
   - Valida `topico.pertenceA(usuario)` (`403` caso contrário).
   - Executa `respostaRepository.desmarcarSolucoesDoTopico(topico.getId())` (update em lote `SET solucao = false WHERE topico.id = :topicoId AND solucao = true`).
   - Marca `resposta.marcarComoSolucao()` (`solucao = true`) e `topico.marcarComoRespondido()` (`status = RESPONDIDO`).

### Fluxo de Bloqueio em Tópico Fechado (`RF-003`)
1. `RespostaService.criar(topicoId, request, autor)`:
   - Busca o tópico (`404` se inexistente).
   - Se `topico.getStatus() == StatusTopico.FECHADO`, lança `ConflictException("Não é possível responder a um tópico fechado.")` -> HTTP `409 Conflict` (`ProblemDetail`).

### Mapeamento Global de Exceções (`GlobalExceptionHandler`)
| Exceção | HTTP Status | `ProblemDetail.title` | Detalhes Extras |
|---|---|---|---|
| `MethodArgumentNotValidException` | `400` | `Dados inválidos` | `errors: [{campo, mensagem}]` |
| `HttpMessageNotReadableException` | `400` | `JSON malformado` | Mensagem amigável |
| `MethodArgumentTypeMismatchException`, `IllegalArgumentException` | `400` | `Requisição inválida` | Mensagem da validação |
| `AuthenticationException` / `RestAuthenticationEntryPoint` | `401` | `Não autorizado` | Mensagem genérica / erro de token |
| `ForbiddenActionException` / `AccessDeniedException` | `403` | `Acesso negado` | Mensagem de autoria |
| `ResourceNotFoundException` / `EntityNotFoundException` | `404` | `Recurso não encontrado` | Mensagem do recurso |
| `ConflictException` / `DataIntegrityViolationException` | `409` | `Conflito de dados` | Duplicidade / tópico fechado |
| `Exception` (fallback) | `500` | `Erro interno do servidor` | Mensagem genérica (sem stacktrace) |

---

## 5. Estratégia de Testabilidade (`RNF-003`)

- **Desacoplamento:** Serviços recebem dependências exclusivamente por injeção via construtor; `TokenService` recebe `secret`, `issuer` e `expirationHours` por `@Value` no construtor, permitindo testes unitários puros sem subir o contexto Spring.
- **Testes Unitários (JUnit 5 + Mockito):**
  - `TokenServiceTest`: geração, extração, expiração, assinatura inválida, token malformado e secret vazio.
  - `TopicoServiceTest`: criação, duplicidade (`409`), atualização/exclusão anti-IDOR (`403`), não encontrado (`404`).
  - `RespostaServiceTest`: criação em tópico aberto, bloqueio em tópico `FECHADO` (`409`), substituição de solução única, anti-IDOR (`403`).
- **Testes de Integração (`@SpringBootTest` + `@AutoConfigureMockMvc` + H2 `MODE=MySQL` + Flyway):**
  - Perfil `test` executa as migrations reais (`V1`, `V2`, `V3`) com `ddl-auto=validate`.
  - Cobertura 50/50 (cenários positivos e negativos) em `AuthAndSecurityIntegrationTest` e `TopicoAndRespostaIntegrationTest`, incluindo validação explícita de *soft delete* (preservação de tópicos/respostas + `401` em login e JWT antigo), solução única (troca de solução entre respostas) e bloqueio `409` em tópico `FECHADO`.
