# CacheWise REST API

Base URL in local development: `http://localhost:8080`

Except for health, login, registration, and OpenAPI documentation, endpoints require `Authorization: Bearer <JWT>`.

## Authentication

### `POST /api/v1/auth/register`

```json
{
  "fullName": "Example User",
  "username": "example.user",
  "email": "example@example.com",
  "password": "StrongPass1!",
  "confirmPassword": "StrongPass1!"
}
```

Returns a bearer token. Passwords require at least eight characters, uppercase and lowercase letters, a number, and a special character. Username and email must be unique.

### `POST /api/v1/auth/login`

```json
{ "username": "example.user", "password": "StrongPass1!" }
```

The `username` field accepts either username or email.

### `GET /api/v1/auth/me`

Returns the authenticated account profile.

## Cache API

### `POST /api/v1/query`

```json
{ "query": "Explain Java streams", "namespace": "project-alpha" }
```

The owner is derived from the JWT, never from request JSON.

### `GET /api/v1/history?namespace=project-alpha`

Returns the latest 50 query records for the authenticated user and namespace.

### `GET /api/v1/analytics?namespace=project-alpha`

Returns query totals, hit/miss counts, model calls, hit rate, and latency averages scoped to the authenticated user and namespace.

## Operations

- `GET /api/v1/health`
- `GET /actuator/health`
- Swagger UI: `/swagger-ui/index.html`
- OpenAPI JSON: `/v3/api-docs`
