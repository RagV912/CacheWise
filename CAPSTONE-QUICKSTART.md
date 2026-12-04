# CacheWise Capstone Edition — Quick Start

This snapshot keeps the existing Spring Boot semantic-cache backend and adds a compact React interface with three views: Overview, AI Playground, and Query History.

## Requirements

- Java 21
- MySQL 8
- Redis (the configured Upstash Redis URL is supported)
- Node.js and npm
- API credentials for Gemini embeddings and at least one chat provider

## 1. Configure environment

From the project root, copy `.env.example` to `.env` and enter your own credentials.

The backend imports the root `.env` when launched from the `backend` directory. Do not commit `.env` or share its contents.

## 2. Start the backend

Open a terminal:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The API runs at `http://localhost:8080`.

## 3. Start the frontend

Open a second terminal from the project root:

```powershell
cd frontend
npm ci
npm run dev
```

Open the Vite URL printed in the terminal (normally `http://localhost:5173`).

The Vite development server proxies `/api/*` requests to `http://localhost:8080`, so no separate frontend CORS configuration is required for local development.

## 4. Demo flow

1. Set the namespace field to `project-alpha`.
2. Open AI Playground and submit `What is Java programming language?`.
3. Submit the exact same question again; expect a cache HIT.
4. Try `Can you explain what Java is as a programming language?`; a semantic HIT depends on the embedding similarity score meeting the configured threshold.
5. Open Overview and Query History to see records returned by the backend.

## API endpoints used by the UI

- `POST /api/v1/query` — body: `{ "query": "...", "namespace": "project-alpha" }`
- `GET /api/v1/analytics?namespace=project-alpha`
- `GET /api/v1/history?namespace=project-alpha`

## Scope notes

- The UI displays live backend responses; it does not seed fake analytics.
- Token totals in Query History are the provider-reported generation tokens stored by the current backend. Embedding token usage and monetary cost calculation are not currently included.
- The current backend has no login/JWT layer. This capstone snapshot is intended for a local controlled demonstration, not public multi-user deployment.
- Redis vector and answer expiration are not coordinated in the current backend. Treat lifecycle hardening as follow-up work before production use.
