# CacheWise Demo Walkthrough

1. Start backend and frontend (or use Docker Compose).
2. Sign in using the existing demo credentials from the private root `.env`.
3. Open Overview and explain total queries, hit rate, misses, provider calls, and latency.
4. Open AI Playground and submit a new question; show a MISS and provider.
5. Submit the same question again; show a HIT.
6. Submit a paraphrase and explain semantic similarity.
7. Change project namespace and show namespace separation.
8. Sign out, create a new account, and repeat a query.
9. Explain that each public account receives an isolated Redis namespace and owner-scoped MySQL history/analytics.
10. Open Query History and Swagger UI; walk through JWT-protected endpoints.
11. Explain the fallback provider manager, database schema, validation, tests, Git history, Docker Compose, and CI workflow.

Do not display API keys, database passwords, JWT secrets, or password hashes during the demo.
