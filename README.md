# NB Assistant AI

Assistente corporativo com **Java 21**, **Spring Boot**, **Spring Security + JWT**, **Flyway + Neon PostgreSQL**, **Spring AI (Gemini + PGVector)**, empacotado em **Docker** para **Render** e frontend compatível com **Cloudflare Pages**.

## Arquitetura

- **Backend:** Java 21, Spring Boot 3.5.5, Spring Security (JWT stateless), Spring Data JPA, Flyway.
- **Banco de Dados:** Neon PostgreSQL (produção, sem `-pooler` na URL JDBC, pool HikariCP limitado) e H2 em memória (testes).
- **Deploy:** Docker multi-stage build (`512 MB RAM`, `-Xmx384m -XX:+UseSerialGC`) no Render + frontend no Cloudflare Pages.

## Execução Local

1. Copie o arquivo de exemplo e preencha suas credenciais:
   ```bash
   cp .env.example .env
   ```
2. Execute a aplicação:
   ```bash
   ./mvnw spring-boot:run
   ```
3. Execute os testes:
   ```bash
   ./mvnw clean verify
   ```

## Variáveis de Ambiente

| Variável | Descrição | Exemplo / Padrão |
| :--- | :--- | :--- |
| `DB_URL` | URL JDBC do PostgreSQL (sem `-pooler`) | `jdbc:postgresql://SEU-HOST.sa-east-1.aws.neon.tech/seu_banco?sslmode=require` |
| `DB_USER` | Usuário do banco de dados | `seu_usuario` |
| `DB_PASSWORD` | Senha do banco de dados | `sua_senha` |
| `JWT_SECRET` | Chave secreta JWT (mínimo 32 caracteres) | `sua_chave_secreta_jwt_com_32_chars` |
| `ADMIN_EMAIL` | E-mail do administrador inicial | `admin@sistema.com` |
| `ADMIN_PASSWORD` | Senha do administrador inicial (opcional) | `sua_senha_admin` |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas no CORS | `http://localhost:8080,https://*.pages.dev` |
| `PORT` | Porta HTTP do servidor | `8080` |
