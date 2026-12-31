# Design Técnico — Hotel Alura (Plataforma Full-Stack de Gestão Hoteleira)

## 1. Arquitetura Geral do Sistema

O projeto **Hotel Alura** é isolado na subpasta `hotel-alura/` (mantendo o projeto ForumHub intacto na raiz do repositório) e segue arquitetura desacoplada Full-Stack:

```text
hotel-alura/
├── docker-compose.yml                     # Orquestra MySQL 8 + Backend (Spring Boot) + Frontend (Nginx proxy /api)
├── .env.example                           # Variáveis externalizadas (zero segredos reais no Git)
├── .gitignore                             # Ignora .env, target/, node_modules/, dist/, *.class
├── README.md                              # Guia de execução local, Docker, credenciais seed e testes
├── backend/                               # API REST Java 21+ (compatível com Java 25) + Spring Boot 3.5.x + Maven
│   ├── Dockerfile                         # Multi-stage non-root (maven:3.9-eclipse-temurin-21 -> temurin-21-jre-alpine)
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/br/com/bevilacqua/hotelalura/
│       │   │   ├── HotelAluraApplication.java
│       │   │   ├── controller/            # AuthController, UsuarioController, HospedeController, ReservaController
│       │   │   ├── service/               # AuthService, UsuarioService, HospedeService, ReservaService
│       │   │   ├── domain/
│       │   │   │   ├── usuario/           # Usuario (UserDetails), Role (GERENTE, FUNCIONARIO), DTOs record
│       │   │   │   ├── hospede/           # Hospede, DTOs record
│       │   │   │   └── reserva/           # Reserva, FormaPagamento, DTOs record, CalculadoraDiarias
│       │   │   ├── repository/            # UsuarioRepository, HospedeRepository, ReservaRepository
│       │   │   └── infra/
│       │   │       ├── security/          # SecurityConfigurations, SecurityFilter, TokenService, CustomUserDetailsService, EntryPoint, DeniedHandler
│       │   │       ├── exception/         # GlobalExceptionHandler (RFC 7807 ProblemDetail) + exceções de domínio
│       │   │       └── springdoc/         # SpringDocConfigurations (Info + Bearer JWT SecurityScheme)
│       │   └── resources/
│       │       ├── application.properties
│       │       └── db/migration/
│       │           ├── V1__create-table-usuarios.sql
│       │           ├── V2__create-table-hospedes.sql
│       │           ├── V3__create-table-reservas.sql
│       │           └── V4__seed-usuario-gerente.sql
│       └── test/
│           ├── resources/application-test.properties
│           └── java/br/com/bevilacqua/hotelalura/
│               ├── domain/reserva/CalculadoraDiariasTest.java
│               ├── infra/security/TokenServiceTest.java
│               ├── service/ReservaServiceTest.java
│               ├── service/HospedeServiceTest.java
│               ├── service/UsuarioServiceTest.java
│               └── integration/
│                   ├── AuthAndUsuariosIntegrationTest.java
│                   └── HospedesAndReservasIntegrationTest.java
└── frontend/                              # SPA React 19 + TypeScript + Vite
    ├── Dockerfile                         # Multi-stage non-root (node:22-alpine -> nginxinc/nginx-unprivileged:alpine)
    ├── nginx.conf                         # SPA fallback (try_files) + reverse proxy /api -> backend:8080
    ├── .dockerignore
    ├── package.json
    ├── tsconfig.json
    ├── vite.config.ts                     # Proxy /api em dev + configuração Vitest
    └── src/
        ├── main.tsx
        ├── App.tsx
        ├── types/                         # Tipos TS espelhando os DTOs record da API + ProblemDetail
        ├── services/                      # api.ts (fetch wrapper JWT + RFC 7807), authService, usuarioService, hospedeService, reservaService
        ├── context/                       # AuthContext.tsx (JWT, nome, role, login/logout, auto-logout em 401)
        ├── utils/                         # formatters.ts (BRL, telefone, datas, cálculo prévio de diárias)
        ├── components/                    # Layout/Header (nome + cargo + logout), ProtectedRoute, RoleGuard, ConfirmDialog, AlertBanner
        └── pages/
            ├── LoginPage.tsx
            ├── DashboardPage.tsx
            ├── HospedesPage.tsx           # Cadastro/Edição de Hóspedes
            ├── ReservasPage.tsx           # Cadastro/Edição de Reservas (seletor ID + nome completo, prévia BRL)
            ├── BuscaPage.tsx              # Abas Reservas e Hóspedes (geral, sobrenome parcial, nº reserva, editar/excluir)
            └── UsuariosPage.tsx           # Somente GERENTE: listar, criar e ativar/desativar funcionários
```

### Responsabilidades por Camada (Backend)
- **Controller (`/api/**`):** Recebe DTOs `record` validados com Bean Validation (`@Valid`), extrai o usuário autenticado exclusivamente via `@AuthenticationPrincipal Usuario` (jamais aceitando `usuarioId` no payload), aplica `@PreAuthorize("hasRole('GERENTE')")` em `/api/usuarios/**` e devolve `ResponseEntity` com status semântico (`200`, `201` + `Location`, `204`).
- **Service:** Orquestra transações (`@Transactional`), garante unicidade de e-mail (*trim* + *lowercase*), impede autodesativação de gerente, valida integridade referencial antes de excluir hóspede (`409 Conflict` se houver reservas), valida `dataSaida > dataEntrada` e `valorDiaria > 0`, calcula `valorTotal` com `BigDecimal` (`RoundingMode.HALF_UP`, escala 2) e gera `numeroReserva` numérico único.
- **Domain / Repository:** Entidades JPA com invariantes explícitos; queries 100% via Spring Data JPA / JPQL parametrizado (zero concatenação SQL — `RI-003`), utilizando `LEFT JOIN` ou consultas independentes para garantir que hóspedes sem reserva apareçam na busca (`RF-004`).
- **Infra:** Spring Security Stateless com `auth0/java-jwt` (`HMAC256`) + `BCryptPasswordEncoder`, CORS configurável via propriedade, `GlobalExceptionHandler` (`@Order(Ordered.HIGHEST_PRECEDENCE)`) em RFC 7807 (`ProblemDetail`) e Swagger UI (`/swagger-ui.html`, `/v3/api-docs`).

---

## 2. Modelo de Dados e Migrations Flyway

### Diagrama Entidade-Relacionamento
- `usuarios` (1) ──< (N) `hospedes` (`hospedes.usuario_id -> usuarios.id`, `ON DELETE RESTRICT`)
- `usuarios` (1) ──< (N) `reservas` (`reservas.usuario_id -> usuarios.id`, `ON DELETE RESTRICT`)
- `hospedes` (1) ──< (N) `reservas` (`reservas.hospede_id -> hospedes.id`, `ON DELETE RESTRICT`)

### Schema e Constraints

#### `V1__create-table-usuarios.sql`
| Coluna | Tipo SQL | Constraints | Observações |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Identificador único |
| `nome` | `VARCHAR(120)` | `NOT NULL` | Nome completo exibido no cabeçalho |
| `email` | `VARCHAR(180)` | `NOT NULL`, `UNIQUE (uk_usuarios_email)` | Armazenado em lowercase + trim |
| `senha` | `VARCHAR(255)` | `NOT NULL` | Hash BCrypt (`$2a$`/`$2b$`) |
| `role` | `VARCHAR(20)` | `NOT NULL` | `GERENTE` ou `FUNCIONARIO` |
| `ativo` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Permite ativar/desativar preservando FKs |
| `data_criacao` | `DATETIME` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` | Auditoria de criação |

#### `V2__create-table-hospedes.sql`
| Coluna | Tipo SQL | Constraints | Observações |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Identificador único |
| `nome` | `VARCHAR(100)` | `NOT NULL` | Primeiro nome |
| `sobrenome` | `VARCHAR(100)` | `NOT NULL` | Indexado (`idx_hospedes_sobrenome`) para busca parcial |
| `data_nascimento` | `DATE` | `NOT NULL` | `LocalDate` (deve ser no passado) |
| `nacionalidade` | `VARCHAR(80)` | `NOT NULL` | Ex.: `Brasileira`, `Portuguesa` |
| `telefone` | `VARCHAR(30)` | `NOT NULL` | Formatado (ex.: `(11) 99999-9999`) |
| `usuario_id` | `BIGINT` | `NOT NULL`, `FK -> usuarios(id)` | Usuário autenticado que realizou o cadastro |
| `data_criacao` | `DATETIME` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` | Auditoria de criação |

#### `V3__create-table-reservas.sql`
| Coluna | Tipo SQL | Constraints | Observações |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Identificador único |
| `numero_reserva` | `VARCHAR(20)` | `NOT NULL`, `UNIQUE (uk_reservas_numero)` | Numérico único gerado no backend (ex.: `2026000001`) |
| `hospede_id` | `BIGINT` | `NOT NULL`, `FK -> hospedes(id)` | Restringe exclusão do hóspede enquanto houver reservas |
| `data_entrada` | `DATE` | `NOT NULL` | `LocalDate` (check-in) |
| `data_saida` | `DATE` | `NOT NULL` | `LocalDate` (check-out, obrigatoriamente `> data_entrada`) |
| `valor_diaria` | `DECIMAL(10,2)` | `NOT NULL` | Deve ser `> 0.00` (padrão `250.00`) |
| `valor_total` | `DECIMAL(12,2)` | `NOT NULL` | Calculado no backend: `dias × valor_diaria` |
| `forma_pagamento` | `VARCHAR(30)` | `NOT NULL` | `CARTAO_CREDITO`, `CARTAO_DEBITO`, `PIX`, `DINHEIRO`, `BOLETO` |
| `usuario_id` | `BIGINT` | `NOT NULL`, `FK -> usuarios(id)` | Extraído exclusivamente do JWT |
| `data_criacao` | `DATETIME` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` | Auditoria de criação |

#### `V4__seed-usuario-gerente.sql`
- Insere o usuário gerente inicial (`email = 'gerente@hotelalura.com'`, `nome = 'Gerente Hotel Alura'`, `role = 'GERENTE'`, `ativo = TRUE`) usando exclusivamente **hash BCrypt** pré-computado (nunca senha em texto puro).
- A senha de desenvolvimento correspondente ao hash fica documentada apenas no `hotel-alura/README.md` (fora do código-fonte e de `application.properties`), e a migration usa `WHERE NOT EXISTS` para ser idempotente.

---

## 3. Contratos e Interfaces de API REST (`/api`)

### 3.1 Autenticação (Público)
| Método | Rota | Request DTO (`record`) | Response DTO / Status |
|---|---|---|---|
| `POST` | `/api/auth/login` | `LoginRequest(email, senha)` | `200 OK` `AuthResponse(token, tipo="Bearer", expiraEm, usuario: UsuarioResumo(id, nome, email, role))` · `400` · `401` |
| `GET` | `/api/auth/me` *(JWT)* | — | `200 OK` `UsuarioResumo(id, nome, email, role)` · `401` |

- **Claims do JWT (`HMAC256`):** `iss = "hotel-alura-api"`, `sub = usuario.email`, `id = usuario.id`, `nome = usuario.nome`, `role = usuario.role.name()`, `exp = now + expirationHours`.
- **Bloqueio de usuário inativo:** Tanto `CustomUserDetailsService` quanto `SecurityFilter` consultam `findByEmailAndAtivoTrue(email)`, retornando `401 Unauthorized` para contas desativadas.

### 3.2 Gestão de Usuários (Somente `GERENTE` — `403 Forbidden` para `FUNCIONARIO`)
| Método | Rota | Request DTO (`record`) | Response DTO / Status |
|---|---|---|---|
| `GET` | `/api/usuarios` | — | `200 OK` `List<UsuarioResponse(id, nome, email, role, ativo, dataCriacao)>` · `401` · `403` |
| `POST` | `/api/usuarios` | `CriarUsuarioRequest(nome, email, senha>=8, role)` | `201 Created` (`Location: /api/usuarios/{id}`) `UsuarioResponse` · `400` · `401` · `403` · `409` (e-mail duplicado) |
| `PATCH` | `/api/usuarios/{id}/status` | `AtualizarStatusUsuarioRequest(ativo)` | `200 OK` `UsuarioResponse` · `400` (autodesativação) · `401` · `403` · `404` |

> **RI-001:** Nenhum DTO de resposta (`AuthResponse`, `UsuarioResumo`, `UsuarioResponse`) expõe `senha` ou hash.

### 3.3 Hóspedes (JWT obrigatório: `GERENTE` ou `FUNCIONARIO`)
| Método | Rota | Query / Request DTO (`record`) | Response DTO / Status |
|---|---|---|---|
| `GET` | `/api/hospedes` | `?termo=` (opcional: busca parcial *case-insensitive* por `sobrenome` ou `nome` se informado; vazio lista todos inclusive sem reservas) | `200 OK` `List<HospedeResponse(id, nome, sobrenome, nomeCompleto, dataNascimento, nacionalidade, telefone, usuarioId, usuarioNome, totalReservas, dataCriacao)>` · `401` |
| `GET` | `/api/hospedes/{id}` | — | `200 OK` `HospedeResponse` · `401` · `404` |
| `POST` | `/api/hospedes` | `HospedeRequest(nome, sobrenome, dataNascimento, nacionalidade, telefone)` | `201 Created` (`Location: /api/hospedes/{id}`) `HospedeResponse` · `400` · `401` |
| `PUT` | `/api/hospedes/{id}` | `HospedeRequest(nome, sobrenome, dataNascimento, nacionalidade, telefone)` | `200 OK` `HospedeResponse` · `400` · `401` · `404` |
| `DELETE` | `/api/hospedes/{id}` | — | `204 No Content` · `401` · `404` · `409 Conflict` (se existir reserva vinculada) |

### 3.4 Reservas (JWT obrigatório: `GERENTE` ou `FUNCIONARIO`)
| Método | Rota | Query / Request DTO (`record`) | Response DTO / Status |
|---|---|---|---|
| `GET` | `/api/reservas` | `?termo=` (opcional: vazio lista todas; se puramente numérico `^\d+$` filtra por `numeroReserva` exato/parcial ou `id`; se texto filtra por `hospede.sobrenome` *case-insensitive* `LIKE %termo%`) | `200 OK` `List<ReservaResponse(id, numeroReserva, hospedeId, hospedeNomeCompleto, hospedeSobrenome, dataEntrada, dataSaida, quantidadeDiarias, valorDiaria, valorTotal, formaPagamento, usuarioId, usuarioNome, dataCriacao)>` · `401` |
| `GET` | `/api/reservas/{id}` | — | `200 OK` `ReservaResponse` · `401` · `404` |
| `POST` | `/api/reservas` | `ReservaRequest(hospedeId, dataEntrada, dataSaida, valorDiaria?, formaPagamento)` | `201 Created` (`Location: /api/reservas/{id}`) `ReservaResponse` · `400` (`dataSaida <= dataEntrada` ou `valorDiaria <= 0`) · `401` · `404` (`hospedeId` inexistente) |
| `PUT` | `/api/reservas/{id}` | `ReservaRequest(hospedeId, dataEntrada, dataSaida, valorDiaria?, formaPagamento)` | `200 OK` `ReservaResponse` (recalcula `valorTotal`, preserva `numeroReserva`) · `400` · `401` · `404` |
| `DELETE` | `/api/reservas/{id}` | — | `204 No Content` · `401` · `404` |

### 3.5 Regras de Cálculo e Geração no Backend
- **`CalculadoraDiarias` (componente puro/desacoplado):**
  - Valida `dataEntrada != null`, `dataSaida != null`, `dataSaida.isAfter(dataEntrada)` (mínimo 1 diária; caso contrário lança `BusinessRuleException` -> `400 Bad Request`).
  - Se `valorDiaria == null`, aplica `valorDiariaPadrao` (`250.00`, injetado via `@Value("${hotel.reserva.valor-diaria-padrao:250.00}")`).
  - Valida `valorDiaria.compareTo(BigDecimal.ZERO) > 0` (caso contrário `400 Bad Request` — `RI-004`).
  - Calcula `dias = ChronoUnit.DAYS.between(dataEntrada, dataSaida)` e `valorTotal = valorDiaria.multiply(BigDecimal.valueOf(dias)).setScale(2, RoundingMode.HALF_UP)`.
- **Geração de `numeroReserva`:**
  - Formato puramente numérico de 10 dígitos: `YYYY` + sequência de 6 dígitos (ex.: `2026000001`), gerada a partir do maior número existente no ano ou fallback com verificação de unicidade no `ReservaRepository.existsByNumeroReserva(...)`.

---

## 4. Arquitetura e Fluxos do Frontend (React 19 + TypeScript + Vite)

### Rotas e Proteção
- `/login` — `LoginPage`: formulário e-mail + senha, exibe erros de `ProblemDetail` (`401`/`400`), redireciona ao Dashboard após login.
- `/` — `DashboardPage` (protegida): resumo rápido (total de hóspedes, total de reservas, atalhos para Novo Hóspede, Nova Reserva, Busca e Gestão de Usuários se `GERENTE`).
- `/hospedes` — `HospedesPage` (protegida): formulário de cadastro/edição de hóspede com máscara de telefone `(99) 99999-9999` e lista recente.
- `/reservas` — `ReservasPage` (protegida): formulário de cadastro/edição de reserva com seleção de hóspede exibindo **`#<id> — <Nome Completo>`**, campo `valorDiaria` pré-preenchido com `R$ 250,00`, cálculo prévio visual em tempo real em BRL (`Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })`) e seleção de `formaPagamento`.
- `/busca` — `BuscaPage` (protegida):
  - Campo de busca único com placeholder claro (*"Buscar por sobrenome ou número da reserva..."*) e botão Limpar.
  - Abas **Reservas** e **Hóspedes** com contador de resultados.
  - Ao pesquisar vazio, carrega todos os registros (incluindo hóspedes sem reserva).
  - Ações **Editar** (abre formulário preenchido / navega com estado) e **Excluir** (modal de confirmação + recarregamento automático da tabela + exibição de erro `409 Conflict` se tentar excluir hóspede com reservas).
- `/usuarios` — `UsuariosPage` (protegida + `RoleGuard` para `GERENTE`): tabela de usuários, formulário para cadastrar novo `FUNCIONARIO`/`GERENTE` e botão Ativar/Desativar (desabilitado na própria linha do gerente logado).

### Cabeçalho Persistente
- Exibe logo **Hotel Alura**, navegação principal (item *Usuários* renderizado apenas para `GERENTE`), **nome do usuário**, badge do **cargo** (`GERENTE` / `FUNCIONARIO`) e botão **Sair** (limpa token/estado e redireciona para `/login`).

---

## 5. Tratamento de Erros (RFC 7807 `ProblemDetail`)

O `GlobalExceptionHandler` (`@RestControllerAdvice`, `@Order(Ordered.HIGHEST_PRECEDENCE)`) e os handlers do Spring Security (`RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`) padronizam todas as respostas de erro em `application/problem+json`:

| Situação | HTTP Status | `title` | Comportamento |
|---|---|---|---|
| Bean Validation (`@Valid`), JSON malformado, `dataSaida <= dataEntrada`, `valorDiaria <= 0`, autodesativação | `400 Bad Request` | `Dados inválidos` / `Regra de negócio violada` | Inclui mapa `errors` por campo quando aplicável |
| Credenciais inválidas, JWT ausente/inválido/expirado, usuário inativo | `401 Unauthorized` | `Não autenticado` | Nunca retorna `500`; frontend limpa sessão e redireciona para `/login` |
| `FUNCIONARIO` acessando `/api/usuarios/**` | `403 Forbidden` | `Acesso negado` | Mensagem clara sem expor stack trace |
| Hóspede, Reserva ou Usuário não encontrado | `404 Not Found` | `Recurso não encontrado` | Mensagem identificando o recurso |
| E-mail duplicado ou exclusão de hóspede com reservas vinculadas | `409 Conflict` | `Conflito de integridade` | Impede órfãos e orienta exclusão prévia das reservas |
| Erro inesperado | `500 Internal Server Error` | `Erro interno do servidor` | Loga internamente sem vazar dados sensíveis ou senhas (`RI-001`) |

---

## 6. Estratégia de Testabilidade e Matriz de QA (Regra 50/50)

### Desacoplamento para Testes
- **Backend Unitário (JUnit 5 + Mockito):** `CalculadoraDiariasTest`, `TokenServiceTest`, `ReservaServiceTest`, `HospedeServiceTest`, `UsuarioServiceTest` testam regras de negócio puras sem subir contexto Spring.
- **Backend Integração (`@SpringBootTest` + `MockMvc` + H2 modo MySQL + Flyway):** Executa todas as migrations `V1`..`V4` em banco isolado (`application-test.properties`), validando cadeia completa `HTTP -> SecurityFilter -> Controller -> Service -> Repository -> H2`.
- **Frontend (Vitest + React Testing Library + jsdom):** Testes unitários de formatação/cálculo BRL (`formatters.test.ts`) e testes de componentes/fluxos com mock da camada `services/` (`LoginPage.test.tsx`, `ReservasPage.test.tsx`, `BuscaPage.test.tsx`, `UsuariosPage.test.tsx`).

### Matriz de Rastreabilidade (Cobertura 100% dos Requisitos)
| Requisito | Cenários Positivos (50%) | Cenários Negativos / Inversos (50%) |
|---|---|---|
| `RF-001`, `RI-001`, `RI-002` | Login com gerente seed (`200`, JWT com `id`, `nome`, `role`), `GERENTE` lista/cria/ativa-desativa usuários (`201`/`200`), cabeçalho exibe nome+cargo | Login com senha errada (`401`), usuário desativado (`401`), `FUNCIONARIO` em `/api/usuarios` (`403`), autodesativação (`400`), e-mail duplicado (`409`), ausência de `senha` no JSON |
| `RF-002`, `RI-003` | CRUD completo de hóspede (`201`/`200`/`204`), vínculo automático de `usuarioId`, persistência verificada | Exclusão de hóspede com reserva vinculada (`409`), campos obrigatórios ausentes/data futura (`400`), ID inexistente (`404`), termo com caracteres SQLi tratado como texto literal |
| `RF-003`, `RI-004` | Criação de reserva `10/05`–`13/05` com diária `250.00` -> `valorTotal = 750.00` (`201`), `numeroReserva` numérico único, recálculo no `PUT` | `dataSaida == dataEntrada` (`400`), `dataSaida < dataEntrada` (`400`), `valorDiaria <= 0` (`400`), `hospedeId` inexistente (`404`), forma de pagamento inválida (`400`) |
| `RF-004` | Busca vazia lista todos (incluindo hóspede sem reserva), busca numérica filtra por `numeroReserva`, busca textual filtra por sobrenome parcial *case-insensitive*, editar/excluir em ambas as abas | Busca sem resultados retorna lista vazia (`200 []`), tentativa de exclusão com erro `409` exibe alerta sem quebrar a tela |
| `RNF-001..004`, `RI-005` | Flyway `V1`..`V4` + `ddl-auto=validate`, OpenAPI `/v3/api-docs` + `bearer-key`, Dockerfiles non-root + `docker-compose.yml` com healthcheck | Zero segredos hardcoded no código/`application.properties`, `.env` listado no `.gitignore` |

---

## 7. Empacotamento Docker e Segurança de Segredos

- **`hotel-alura/backend/Dockerfile`:** Multi-stage build (estágio `build` com Maven + JDK 21; estágio `runtime` com JRE 21 Alpine e usuário *non-root* `appuser`).
- **`hotel-alura/frontend/Dockerfile`:** Multi-stage build (estágio `build` com Node 22 Alpine gerando `dist/`; estágio `runtime` com `nginxinc/nginx-unprivileged:alpine` na porta `8080`, rodando como *non-root*, com `nginx.conf` fazendo proxy `/api/` -> `http://backend:8080/api/` e fallback SPA).
- **`hotel-alura/docker-compose.yml`:** Orquestra `mysql` (MySQL 8 com volume nomeado `hotel_alura_mysql_data` e `healthcheck` via `mysqladmin ping`), `backend` (aguardando `mysql: service_healthy`, com `healthcheck` em `/actuator/health` ou `/v3/api-docs`) e `frontend` (exposto em `${FRONTEND_PORT:-3000}:8080`).
- **Segredos:** Todas as credenciais (`MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, `HOTEL_DIARIA_PADRAO`) são definidas em `hotel-alura/.env.example` e injetadas via ambiente (`RI-005`).
