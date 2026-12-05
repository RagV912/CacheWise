# CacheWise Capstone — Quick Start

CacheWise now runs as three independently deployable Spring Boot services plus the React frontend.

## Services and ports

| Component | Port | Responsibility |
|---|---:|---|
| Auth Service | 8081 | Registration, login, JWT issuance |
| Core/Cache Service | 8080 | Embeddings, Redis semantic cache, AI provider calls |
| Analytics Service | 8082 | Query ingestion, history, analytics |
| React + Nginx | 3000 | Frontend and same-origin API routing |
| MySQL | 3306 | User accounts and query logs |
| Redis | 6379 | Cache vectors and cached answers |

Auth and Analytics use the existing MySQL database and existing tables. The Core service sends query-log events to Analytics over an internal REST endpoint protected by `CACHEWISE_INTERNAL_SERVICE_KEY`. User-facing Analytics endpoints validate the same JWT signing secret issued by Auth.

## Requirements

- Docker Desktop with Docker Compose
- Gemini API key for embeddings
- At least one configured chat provider (Gemini or Groq)

## 1. Configure environment

From the repository root:

```powershell
Copy-Item .env.docker.example .env
```

Set your own values in `.env`. Generate a Base64 JWT secret containing at least 32 random bytes and a separate long random internal service key. Do not commit or share `.env`.

Required values:
- `DB_PASSWORD`
- `GEMINI_API_KEY`
- `GROQ_API_KEY` (optional if Gemini chat is available)
- `CACHEWISE_AUTH_PASSWORD`
- `CACHEWISE_JWT_SECRET`
- `CACHEWISE_INTERNAL_SERVICE_KEY`

## 2. Build and start all services

```powershell
docker compose -f docker-compose.capstone.yml up --build
```

First build can take several minutes while Maven dependencies are downloaded.

## 3. Open CacheWise

- Frontend: http://localhost:3000
- Auth API: http://localhost:8081
- Core API: http://localhost:8080
- Analytics API: http://localhost:8082

The frontend uses Nginx to route `/api/v1/auth/*` to Auth, `/api/v1/analytics` and `/api/v1/history` to Analytics, and remaining API requests to Core.

## 4. Verify the service flow

1. Register a user or sign in.
2. Submit a new prompt in AI Playground; expect a cache MISS.
3. Submit the exact same prompt again; expect a cache HIT.
4. Open Overview and Query History; the data is read from Analytics.
5. Stop Analytics temporarily and submit a query: the cache response should still return, while Core logs a warning that the analytics event was not stored.

## Important implementation notes

- The three Spring Boot applications are independently built and run.
- Auth issues JWTs. Core validates JWTs using the shared signing secret and its existing user lookup. Analytics independently verifies JWT signatures and expiry.
- Core-to-Analytics query logging is synchronous REST with a shared internal key. If Analytics is unavailable, query execution is not failed; that event may be missing from history.
- All services currently share one MySQL database instance. Auth owns `user_accounts`; Analytics owns query-log ingestion and read APIs; Core still retains the JPA mapping for the existing query-log schema during this transition.
- This is a capstone-scale distributed architecture, not a production-ready deployment. It does not include an API gateway, service discovery, message broker, distributed tracing, or independent database servers.
