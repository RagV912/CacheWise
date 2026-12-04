# CacheWise Capstone Architecture

## Runtime components

- **React + TypeScript + Vite**: dashboard, authentication forms, and API integration.
- **Spring Boot 4 / Java 21**: REST API, validation, JWT security, cache orchestration, and provider selection.
- **MySQL 8.4**: accounts, query history, provider configuration, and usage records.
- **Redis Stack**: namespace-specific vector indexes and cached answers.
- **Gemini / Groq**: embedding and generation providers (configured through environment variables).

## Query flow

1. A signed JWT is validated by `JwtAuthenticationFilter`.
2. The authenticated username is taken from the security context; the request cannot supply an owner ID.
3. The API validates the query and namespace.
4. The backend derives a private Redis namespace for each public account. The configured legacy demo account retains its existing namespace so its previous Redis cache remains available.
5. CacheWise generates an embedding and searches only that Redis namespace.
6. A hit returns the stored answer; a miss invokes the provider manager and stores the result.
7. The query log is saved with both the user-visible namespace and authenticated owner username.
8. History and analytics queries filter by both owner and namespace.

## Data migration

Hibernate `ddl-auto=update` adds the nullable `owner_username` column to `query_logs` without dropping existing records. At startup, `DemoAccountBootstrap` attributes rows that have no owner to the configured legacy demo account. New rows are always written with the authenticated username.

Back up MySQL before upgrading. Do not change `ddl-auto` to `create` or `create-drop` on an existing database.

## Account model

`user_accounts` stores full name, unique username, unique email, BCrypt password hash, role, enabled state, and creation time. Public registration always assigns `USER`. Administrative role assignment is intentionally not exposed publicly; an operator must grant `ADMIN` through a controlled database operation.
