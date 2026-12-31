# Hotel Alura — Plataforma Full-Stack de Gestão Hoteleira

Aplicação full-stack moderna para gestão de reservas, hóspedes e equipe de hotelaria, construída com **Spring Boot 3.5 + Java 25 + MySQL 8 + Flyway** no backend (Docker `eclipse-temurin:25`) e **React 19 + TypeScript + Vite** no frontend.

## Funcionalidades Principais
- **Autenticação Stateless JWT + BCrypt** com perfis `GERENTE` e `FUNCIONARIO`.
- **Gestão de Usuários (somente `GERENTE`):** listar, cadastrar e ativar/desativar contas preservando histórico de FKs (`403 Forbidden` para `FUNCIONARIO` e `401 Unauthorized` para usuários inativos).
- **CRUD Completo de Hóspedes:** vínculo automático com `usuarioId` do JWT e bloqueio `409 Conflict` ao tentar excluir hóspede com reservas vinculadas.
- **CRUD Completo de Reservas:** geração automática de `numeroReserva` numérico único (ex.: `2026000001`), seleção de hóspede por `#id — Nome Completo`, cálculo e recálculo automático de `valorTotal` com `BigDecimal` (`dias × valorDiaria`, padrão `R$ 250,00`) e 5 formas de pagamento (`CARTAO_CREDITO`, `CARTAO_DEBITO`, `PIX`, `DINHEIRO`, `BOLETO`).
- **Busca Unificada:** abas de **Reservas** e **Hóspedes**, listagem completa quando vazio (incluindo hóspedes sem reserva), busca numérica por `numeroReserva`/ID e textual por sobrenome parcial *case-insensitive*, com ações de editar e excluir em ambas as abas.
- **Padronização & Documentação:** erros em **RFC 7807 (`ProblemDetail`)** e **OpenAPI 3 / Swagger UI** (`/swagger-ui.html`, `/v3/api-docs`).

## Credenciais Seed (Ambiente de Desenvolvimento)
A migration `V4__seed-usuario-gerente.sql` cria automaticamente um usuário gerente inicial com hash BCrypt (zero senha em texto puro no código):
- **E-mail:** `gerente@hotelalura.com`
- **Senha:** `Gerente@2026`
- **Perfil:** `GERENTE`

## Como Executar com Docker Compose
```bash
cp .env.example .env
# Edite .env com suas credenciais e um JWT_SECRET forte
docker compose up --build -d
```
- **Frontend:** `http://localhost:3000`
- **API REST:** `http://localhost:8080/api`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`

## Execução de Testes Automatizados

### Backend (JUnit 5 + MockMvc + H2 modo MySQL + Flyway)
```bash
cd backend
mvn test
```

### Frontend (Vitest + React Testing Library + Build TypeScript/Vite)
```bash
cd frontend
npm install
npm test
npm run build
```
