# Especificação de Requisitos — Hotel Alura (Plataforma Full-Stack de Gestão Hoteleira)

## 1. Visão Geral e Objetivo de Negócio
Construir uma aplicação full-stack moderna para gestão de reservas e hóspedes de um hotel, substituindo o modelo desktop legado por uma arquitetura **API REST (Spring Boot 3) + Frontend Web (React + Vite) + Banco Relacional (MySQL + Flyway)**. O sistema deve controlar acessos por perfil (`GERENTE` e `FUNCIONARIO`), vincular operações ao usuário autenticado, calcular diárias automaticamente e oferecer busca rápida por sobrenome ou número da reserva.

### Escopo
- **Incluído:** Autenticação JWT com BCrypt e perfis (`GERENTE`, `FUNCIONARIO`), gestão de usuários restrita a `GERENTE` (listar, criar e ativar/desativar), CRUD completo de Hóspedes e Reservas, cálculo automático do valor total da reserva por diárias, busca dinâmica (geral, por sobrenome parcial e por número da reserva), tratamento global de erros (RFC 7807 `ProblemDetail`), documentação OpenAPI/Swagger, testes automatizados (backend e frontend) e empacotamento Docker (`Dockerfile` + `docker-compose.yml`).
- **Fora de Escopo (Não implementar nesta versão):** Gateway de pagamento real, emissão de nota fiscal, gestão de quartos individuais por andar/número e login social (OAuth).

### Decisões de Arquitetura e Negócio Confirmadas
1. **Organização do repositório:** Subpasta dedicada `hotel-alura/` contendo `backend/`, `frontend/`, `docker-compose.yml`, `.env.example`, `.gitignore` e `README.md` (mantendo o projeto ForumHub intacto na raiz).
2. **Gestão de Usuários (`GERENTE`):** Listar, criar e ativar/desativar usuários (`ativo = true/false`), preservando integridade histórica das FKs (sem exclusão física).
3. **Permissões em Hóspedes e Reservas:** Qualquer usuário autenticado (`GERENTE` ou `FUNCIONARIO`) pode criar, listar, buscar, editar e excluir hóspedes e reservas (modelo de recepção compartilhada), vinculando sempre o `usuarioId` autenticado no cadastro.
4. **Número da Reserva e Diária:** `numeroReserva` puramente numérico e único (ex.: `2026000001`), e `valorDiaria` editável no formulário com valor padrão `R$ 250,00` (configurável).

---

## 2. Requisitos Funcionais (RF)

### RF-001 — Autenticação, Perfis (`GERENTE` / `FUNCIONARIO`) e Gestão de Usuários
O sistema deve permitir login com `email` e `senha` via JWT + BCrypt, exibindo na interface o **nome** e o **cargo** (`GERENTE` ou `FUNCIONARIO`) do usuário logado, além de botão de logout. Apenas usuários com papel `GERENTE` podem listar, cadastrar e ativar/desativar usuários (`/api/usuarios`). Usuários inativos (`ativo = false`) não podem autenticar nem usar tokens previamente emitidos; um gerente não pode desativar a própria conta.

- **Critério de Aceite 1 (Seed Inicial e Login):**
  - **Dado** um usuário gerente inicial criado via migration/seed (`V4`, com senha em hash BCrypt)
  - **Quando** fizer login em `POST /api/auth/login`
  - **Então** a API deve retornar HTTP `200 OK` com JWT contendo `id`, `nome` e `role`, e o frontend deve exibir nome e cargo no cabeçalho.
- **Critério de Aceite 2 (Restrição de Papel):**
  - **Dado** um usuário autenticado com papel `FUNCIONARIO`
  - **Quando** tentar chamar `POST /api/usuarios`, `GET /api/usuarios` ou `PATCH /api/usuarios/{id}/status`
  - **Então** o backend deve bloquear com HTTP `403 Forbidden` (mesmo que o menu/botão esteja oculto na interface).
- **Critério de Aceite 3 (Ativação/Desativação):**
  - **Dado** um usuário desativado por um `GERENTE`
  - **Quando** esse usuário tentar fazer login ou acessar rotas protegidas com token antigo
  - **Então** o backend deve retornar HTTP `401 Unauthorized`, preservando os registros históricos vinculados a ele no banco.

### RF-002 — CRUD Completo de Hóspedes
Usuários autenticados (`GERENTE` ou `FUNCIONARIO`) podem **Criar, Listar, Buscar, Editar e Excluir** hóspedes contendo: `nome`, `sobrenome`, `dataNascimento` (`LocalDate`), `nacionalidade`, `telefone` (formatado) e vínculo automático com o `usuarioId` que realizou o cadastro.

- **Critério de Aceite 1 (Cadastro e Edição):**
  - **Dado** dados válidos de um hóspede
  - **Quando** salvar ou editar via API/interface
  - **Então** o registro deve ser persistido no MySQL e refletido imediatamente na listagem.
- **Critério de Aceite 2 (Integridade na Exclusão):**
  - **Dado** um hóspede que possui reservas vinculadas
  - **Quando** tentar excluí-lo
  - **Então** o sistema deve bloquear com HTTP `409 Conflict` e mensagem clara em `ProblemDetail`, impedindo registros órfãos.

### RF-003 — CRUD Completo de Reservas com Cálculo Automático de Diárias
Usuários autenticados podem **Criar, Listar, Editar e Excluir** reservas contendo: `numeroReserva` (gerado automaticamente, único e numérico, ex.: `2026000001`), `hospedeId` (FK obrigatória selecionada por ID + nome completo, nunca apenas por sobrenome), `dataEntrada` (`LocalDate`), `dataSaida` (`LocalDate`, obrigatoriamente posterior à `dataEntrada`), `valorDiaria` (editável, padrão `R$ 250,00`), `valorTotal` (calculado no backend com `BigDecimal`: `dias × valorDiaria`), `formaPagamento` (`CARTAO_CREDITO`, `CARTAO_DEBITO`, `PIX`, `DINHEIRO`, `BOLETO`) e `usuarioId` (extraído exclusivamente do JWT).

- **Critério de Aceite 1 (Cálculo Automático):**
  - **Dado** uma reserva de `10/05` a `13/05` (3 diárias) com diária de `R$ 250,00`
  - **Quando** confirmar a criação em `POST /api/reservas`
  - **Então** o backend deve calcular `valorTotal = 750.00` em `BigDecimal`, gerar o `numeroReserva` numérico único, vincular ao `usuarioId` autenticado e retornar HTTP `201 Created`.
- **Critério de Aceite 2 (Recálculo na Edição):**
  - **Dado** uma reserva existente cujas datas ou `valorDiaria` são alterados em `PUT /api/reservas/{id}`
  - **Quando** a atualização for salva
  - **Então** o backend deve recalcular `valorTotal` em `BigDecimal` mantendo o `numeroReserva` original inalterado.

### RF-004 — Sistema de Busca Unificado (Geral, por Sobrenome e por Nº da Reserva)
A tela de busca deve oferecer abas separadas para **Reservas** e **Hóspedes** com:
- **Busca padrão** (campo vazio): lista todos os registros (incluindo hóspedes que ainda não possuem reserva, sem `INNER JOIN` restritivo).
- **Busca por termo numérico:** filtra reservas pelo `numeroReserva` (ou ID).
- **Busca por texto:** filtra hóspedes e reservas por `sobrenome` (busca parcial *case-insensitive* `LIKE %termo%`).
- Ações de **Editar** e **Excluir** funcionando para **ambas as abas** (Reservas e Hóspedes), com recarregamento automático da tabela e validação de seleção/confirmação.

---

## 3. Requisitos Não Funcionais (RNF)

- **RNF-001 (Stack e Arquitetura):** Backend em **Java 21+ (compatível com Java 25) + Spring Boot 3.5.x + Maven** em `hotel-alura/backend/`, pacote base `br.com.bevilacqua.hotelalura`, DTOs com Java `record`, tratamento global de erros com **RFC 7807 (`ProblemDetail`)** e OpenAPI/Swagger UI. Frontend em **React 19 + TypeScript + Vite** em `hotel-alura/frontend/`, responsivo e com máscaras/formatação BRL.
- **RNF-002 (Banco e Migrations):** MySQL 8 com **Flyway** (`V1` usuários/papéis, `V2` hóspedes, `V3` reservas, `V4` seed do usuário gerente inicial via hash BCrypt).
- **RNF-003 (Testes Automatizados):** Backend com JUnit 5 + `MockMvc` (H2 em modo MySQL no perfil `test`) e Frontend com Vitest + Testing Library, seguindo a regra 50/50 (cenários válidos e inválidos/segurança).
- **RNF-004 (Docker e Segredos):** Zero senhas hardcoded no código ou `application.properties`; credenciais externalizadas em `hotel-alura/.env.example` com `.env` no `.gitignore`. `Dockerfile` multi-stage (*non-root*) para backend e frontend (`nginx-unprivileged` com proxy `/api`) + `hotel-alura/docker-compose.yml` orquestrando MySQL + Backend + Frontend com volumes persistentes e `healthcheck`.

---

## 4. Requisitos Inversos (RI — O que o sistema NUNCA pode fazer)

- **RI-001 (Zero Senha em Texto Puro ou Logada no Console):** Nunca salvar, comparar ou imprimir senhas em texto puro; nunca retornar `senha` em respostas JSON.
- **RI-002 (Zero Escalada de Privilégio):** Um usuário `FUNCIONARIO` nunca pode listar, criar ou alterar status de usuários chamando a API diretamente (`403 Forbidden`).
- **RI-003 (Zero SQL Injection):** 100% das consultas via Spring Data JPA / JPQL parametrizado (zero concatenação de strings SQL).
- **RI-004 (Zero Data Inválida ou Valor Negativo):** Nunca aceitar `dataSaida <= dataEntrada` nem `valorDiaria <= 0`.
- **RI-005 (Zero Vazamento de Segredos no Git):** Nenhum `.env` real, arquivo `.class` compilado ou senha hardcoded pode ser versionado.
