CacheWise – API Guide

1. Introduction

CacheWise is a full-stack semantic AI caching application designed to reduce repeated AI API calls, improve response times, and make AI-powered applications more cost-efficient.

It uses vector embeddings and cosine similarity to identify semantically similar queries and retrieve previously generated answers.

The REST API allows users to authenticate, submit AI queries, retrieve query history, and view cache analytics.

2. Authentication APIs

All authentication endpoints use the /api/v1/auth base path.

2.1 User Registration

* Method: POST
* Endpoint: /api/v1/auth/register

Registers a new user account and returns a JWT token.

Request body:

{
  "fullName": "John Doe",
  "username": "johndoe",
  "email": "john@example.com",
  "password": "Password@123",
  "confirmPassword": "Password@123"
}

Response:

{
  "token": "<JWT_TOKEN>",
  "tokenType": "Bearer",
  "expiresInMs": 86400000
}

The expiration value above is illustrative.

Validation:

* Full name: 2–100 characters.
* Username: 3–50 characters; letters, numbers, dots, underscores and hyphens.
* Email must have a valid email format.
* Password: 8–72 characters, including uppercase, lowercase, a number and a special character.
* Password and confirmation must match.

2.2 User Login

* Method: POST
* Endpoint: /api/v1/auth/login

Authenticates an existing user and returns a JWT token.

Request body:

{
  "username": "johndoe",
  "password": "Password@123"
}

Response:

{
  "token": "<JWT_TOKEN>",
  "tokenType": "Bearer",
  "expiresInMs": 86400000
}

Possible error: 401 Unauthorized for invalid credentials or disabled accounts.

2.3 Get Current User

* Method: GET
* Endpoint: /api/v1/auth/me
* Authentication: Bearer JWT

Returns information about the authenticated account.

Request header:

Authorization: Bearer <JWT_TOKEN>

Response fields:

* id
* fullName
* username
* email
* role
* createdAt

3. AI Query API

3.1 Submit an AI Query

* Method: POST
* Endpoint: /api/v1/query
* Authentication: Bearer JWT

Submits a query for semantic cache processing.

Request headers:

Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json

Request body:

{
  "query": "What is semantic caching?",
  "namespace": "default"
}

The namespace is optional and defaults to default.

Query length must be between 1 and 2,000 characters. Namespace length must not exceed 128 characters.

3.2 Cache HIT Response

A cache HIT occurs when a sufficiently similar query is found and its cached answer is available.

{
  "status": "HIT",
  "namespace": "default",
  "answer": "Semantic caching stores and reuses similar query responses.",
  "similarity": 0.95,
  "cacheId": "example-cache-id"
}

3.3 Cache MISS Response

A cache MISS occurs when no suitable cached answer is found. The application calls an AI provider and stores the generated response.

{
  "status": "MISS",
  "namespace": "default",
  "answer": "Semantic caching identifies similar queries using embeddings.",
  "similarity": 0.0,
  "cacheId": "example-cache-id",
  "provider": "Gemini"
}

The examples above illustrate the response structure.

3.4 Cache Processing

The application performs the following operations:

1. Generates an embedding for the submitted query.
2. Searches for up to five similar vectors.
3. Checks whether similarity meets the configured threshold.
4. Retrieves the cached answer if available.
5. Otherwise, calls an AI provider.
6. Stores the generated answer and vector.
7. Records query information and latency.

The default similarity threshold is 0.90.

4. Query History API

4.1 Retrieve Query History

* Method: GET
* Endpoint: /api/v1/history
* Authentication: Bearer JWT

Retrieves the authenticated user’s previous queries.

Request:

GET /api/v1/history?namespace=default
Authorization: Bearer <JWT_TOKEN>

Query parameter:

Parameter	Default	Description
namespace	default	Filters history by namespace

The API returns up to 50 records, ordered by creation date, newest first.

The response contains a JSON array of QueryLog objects.

An invalid namespace returns HTTP 400.

5. Analytics API

5.1 Retrieve Analytics

* Method: GET
* Endpoint: /api/v1/analytics
* Authentication: Bearer JWT

Provides cache performance statistics for the authenticated user.

Request:

GET /api/v1/analytics?namespace=default
Authorization: Bearer <JWT_TOKEN>

Response example:

{
  "namespace": "default",
  "totalQueries": 100,
  "cacheHits": 70,
  "cacheMisses": 30,
  "modelCalls": 30,
  "hitRatePercentage": 70.0,
  "averageHitLatencyMs": 15.0,
  "averageMissLatencyMs": 850.0,
  "overallAverageLatencyMs": 265.5
}

The values are illustrative.

Analytics fields:

Field	Description
namespace	Selected namespace
totalQueries	Total queries processed
cacheHits	Number of cache hits
cacheMisses	Number of cache misses
modelCalls	Number of AI provider calls
hitRatePercentage	Cache hit percentage
averageHitLatencyMs	Average cache HIT latency
averageMissLatencyMs	Average cache MISS latency
overallAverageLatencyMs	Overall average latency

An invalid namespace returns HTTP 400.

6. Health API

6.1 Check Backend Status

* Method: GET
* Endpoint: /api/v1/health

Checks whether the CacheWise backend is running.

Request:

GET /api/v1/health

Response:

{
  "application": "CacheWise",
  "status": "up",
  "message": "CacheWise backend is running!"
}

No authentication requirement is declared in the HealthController.

7. API Endpoint Summary

Method	Endpoint	Purpose
POST	/api/v1/auth/register	Register a user
POST	/api/v1/auth/login	Authenticate a user
GET	/api/v1/auth/me	Retrieve current user
POST	/api/v1/query	Submit an AI query
GET	/api/v1/history	Retrieve query history
GET	/api/v1/analytics	Retrieve analytics
GET	/api/v1/health	Check backend status

8. Authentication Requirements

Protected API endpoints use JWT-based authentication.

After successful registration or login, the API returns a token.

Include this token in the Authorization header when accessing protected endpoints:

Authorization: Bearer <JWT_TOKEN>

The token is generated using the application’s JWT service.

9. Important Notes

* All API endpoint paths are relative to the backend server.
* Protected endpoints require authentication.
* Query history and analytics are scoped to the authenticated user.
* Cache namespaces are isolated for public user accounts.
* Cache HIT responses reuse stored answers.
* Cache MISS responses invoke the configured AI provider.
* Never expose API keys, passwords, JWT secrets or environment configuration values in documentation.
