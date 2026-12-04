# Wipro Java Full Stack Trainee JD — Capstone Coverage

This is a project coverage map against the supplied **Java Full Stack Engineer Trainee – Campus Hire** job description. The JD is a training and learning-outcome description, not a published scoring rubric or guarantee of selection.

| JD area | CacheWise evidence | Coverage |
|---|---|---|
| Core Java / Java 21 | Java 21 Spring Boot services, records, collections, streams/provider orchestration | Demonstrated in backend; broader language topics are interview knowledge |
| Spring Boot / REST | Controllers, services, Spring Data JPA, validation, error responses | Implemented |
| Spring Security / JWT | BCrypt, stateless JWT, public registration, username/email login, role-based route rule | Implemented |
| SQL / relational database | MySQL entities, repositories, unique constraints, owner-scoped query history | Implemented; normalization/ACID should be explained in walkthrough |
| React / TypeScript | Existing React + TypeScript dashboard, auth forms, fetch integration | Implemented |
| Full-stack integration | Vite proxy, bearer token, registration/login, API validation messages | Implemented |
| API documentation | OpenAPI / Swagger UI with bearer scheme | Implemented |
| Unit testing | JUnit 5 / Mockito tests for registration/login and owner-scoped analytics | Included; execute in target environment |
| Integration testing | Existing Spring context test plus CI service configuration | Included; execution depends on MySQL/Redis availability |
| Coverage / quality | JaCoCo Maven report | Configured |
| Git / Maven | Existing Git repository and Maven wrapper; CI workflow | Configured |
| Logging / monitoring | Spring logging and Actuator health-only exposure | Basic implementation |
| Docker / Compose | Backend, frontend, MySQL and Redis Stack compose setup | Included; local environment verification required |
| CI/CD | GitHub Actions build/test workflow | Included; pipeline execution requires push to GitHub |
| Microservices / Kubernetes / cloud | Architecture awareness documented; CacheWise itself is a modular monolith | Awareness only, not implemented |
| Responsible AI | AI provider abstraction and explicit provider configuration | Demonstrated; explain validation of AI output and secret handling |

## Deliberate capstone scope

CacheWise remains a modular monolith backed by MySQL and Redis. The capstone does not claim to implement Kubernetes deployment, a production multi-tenant billing platform, email verification, password reset, MFA, or enterprise identity federation.
