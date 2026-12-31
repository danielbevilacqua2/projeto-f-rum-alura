# Projetos ONE — Oracle Next Education (Alura 2024)

Portfólio monorepo com dois projetos completos desenvolvidos no programa **ONE — Oracle Next Education (Alura)**, modernizados para **Java 25 + Spring Boot 3.5**, **React 19 + TypeScript + Vite**, **MySQL 8 + Flyway**, **Docker (multi-stage *non-root*)** e validados com engenharia de qualidade orientada a especificações (**SDD + QA Modelo V**).

---

## Visão Comparativa dos Projetos

| Projeto | Tipo | Pasta | Stack Principal | Segurança & Padrões | Testes Automatizados | Documentação & QA |
|---|---|---|---|---|---|---|
| **FórumHub API** | Backend API REST | [`forum-hub/`](./forum-hub/) | Java 25, Spring Boot 3.5, Spring Data JPA, MySQL 8, Flyway, Docker (`eclipse-temurin:25`) | JWT (`HMAC256`) + BCrypt, Anti-IDOR, *Soft Delete*, RFC 7807 (`ProblemDetail`), OpenAPI/Swagger | **21/21** (JUnit 5 + Mockito + `MockMvc` + H2 MySQL) | [README](./forum-hub/README.md) · [Specs](./forum-hub/specs/forum-hub/) · [QA](./forum-hub/docs/qa/) |
| **Hotel Alura** | Full-Stack Web (API + SPA) | [`hotel-alura/`](./hotel-alura/) | Java 25, Spring Boot 3.5, React 19, TypeScript, Vite, MySQL 8, Flyway, Docker (`eclipse-temurin:25` + `nginx-unprivileged`) | JWT + BCrypt, RBAC (`GERENTE`/`FUNCIONARIO`), `BigDecimal`, RFC 7807 (`ProblemDetail`), OpenAPI/Swagger | **38/38** (**25** Backend `MockMvc` + **13** Frontend Vitest/RTL) | [README](./hotel-alura/README.md) · [Specs](./hotel-alura/specs/hotel-alura/) · [QA](./hotel-alura/docs/qa/) |

---

## Estrutura do Monorepo

```text
.
├── forum-hub/                 # API REST de fórum de dúvidas (Spring Boot 3.5 + Java 25)
│   ├── src/                   # Código-fonte, migrations Flyway (V1..V3) e testes
│   ├── specs/forum-hub/       # Especificações SDD (requirements, design, tasks)
│   ├── docs/qa/               # Artefatos de QA (plano, casos de teste, incidentes, sumário)
│   ├── Dockerfile             # Multi-stage non-root (eclipse-temurin:25-jdk -> 25-jre)
│   ├── docker-compose.yml     # API + MySQL 8 com volume persistente e healthcheck
│   └── .env.example           # Variáveis externalizadas (zero segredos no Git)
│
├── hotel-alura/               # Plataforma Full-Stack de gestão hoteleira
│   ├── backend/               # API REST Spring Boot 3.5 + Java 25 + Flyway (V1..V4)
│   ├── frontend/              # SPA React 19 + TypeScript + Vite + Vitest/RTL + Nginx proxy /api
│   ├── specs/hotel-alura/     # Especificações SDD (requirements, design, tasks)
│   ├── docs/qa/               # Artefatos de QA (plano, casos de teste, incidentes, sumário)
│   ├── docker-compose.yml     # MySQL 8 + Backend + Frontend com volumes e healthchecks
│   └── .env.example           # Variáveis externalizadas (zero segredos no Git)
│
├── .gitignore                 # Regras unificadas para Java/Maven, Node/Vite, IDEs e segredos
└── README.md                  # Este portfólio
```

---

## Execução Rápida

### 1. FórumHub API ([`forum-hub/`](./forum-hub/))
```bash
cd forum-hub
cp .env.example .env
docker compose up --build -d
# Testes locais (Java 25 + Maven):
mvn clean test
```

### 2. Hotel Alura Full-Stack ([`hotel-alura/`](./hotel-alura/))
```bash
cd hotel-alura
cp .env.example .env
docker compose up --build -d
# Testes locais Backend (Java 25 + Maven):
cd backend && mvn clean test
# Testes e Build Frontend (Node + Vitest + Vite):
cd ../frontend && npm install && npm test && npm run build
```

---

## Garantias de Qualidade e Segurança
- **Zero segredos versionados:** todas as credenciais e chaves JWT são externalizadas via `.env.example` (`.env` bloqueado no `.gitignore`).
- **Containers *non-root*:** todas as imagens de produção rodam com usuários sem privilégios (`forumhub`, `appuser` e `nginx-unprivileged`).
- **Rastreabilidade 100% SDD + QA (Regra 50/50):** cada projeto conta com especificações (`requirements.md`, `design.md`, `tasks.md`), matriz de rastreabilidade, testes positivos e negativos/inversos e sumário formal de testes.
