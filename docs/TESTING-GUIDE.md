# CacheWise Testing Guide

## 1. Project Testing Overview

CacheWise is a full-stack semantic AI caching application. It accepts user questions, looks for exact or semantically similar prompts in a user's namespace, and returns a cached answer when a match meets the configured similarity threshold. Otherwise, it requests an answer from a configured AI provider. The application also records query history and presents usage and cache analytics.

Testing helps confirm that authentication, input handling, AI responses, cache behavior, query history, and analytics work as expected and that each user's data remains isolated. This guide describes manual functional checks; it does not report completed test results.

Features covered:

- User registration and login
- AI query submission and response display
- Cache MISS, exact-match HIT, and semantic-match behavior
- Query history and cache status details
- Query totals and cache HIT/MISS analytics

## 2. User Registration and Login Testing

Use the registration and login screens. For successful registration, use a new email address. For invalid cases, verify that the application gives a clear validation or authentication error and does not create a session. Never put real passwords or secrets in this guide.

## 3. AI Query Testing

Use the authenticated AI Playground with a configured provider. Submit a clear, non-sensitive question and confirm that a response is displayed. An empty query should be rejected or left unsubmitted with suitable feedback; it should not create a normal successful query result.

## 4. Cache Testing

Use the same account and namespace for related cache checks. A first-time query should be a MISS. Repeating the exact query should be a HIT. A paraphrase can produce a HIT when its similarity meets the configured threshold; otherwise, it should be a MISS and go to the configured AI provider. The repository README documents a current similarity threshold of 0.90. Record the observed cache status when actually running these checks.

## 5. Query History Testing

Open Query History after submitting queries. Confirm that prior queries appear for the signed-in user and that opening or viewing an entry shows the relevant prompt, response, provider, latency, and cache status when those fields are available. Confirm that entries from another account are not shown.

## 6. Analytics Testing

Open the Overview dashboard after creating known query activity. Confirm that the total query count reflects the submitted queries and that HIT and MISS statistics reflect their recorded outcomes. Compare displayed totals with the entries in Query History for the same account and namespace. Analytics values may depend on the dashboard's documented aggregation scope.

## 7. Test Case Table

| Test ID | Feature | Test Scenario | Expected Result | Status |
|---|---|---|---|---|
| TC01 | Registration | Register with valid required details and a new email | Account is created and the user can proceed to sign in | Not Executed |
| TC02 | Registration | Submit registration with required details missing | Validation feedback is shown and no account is created | Not Executed |
| TC03 | Registration | Submit malformed email or a password that violates requirements | Validation feedback is shown and no account is created | Not Executed |
| TC04 | Login | Log in with correct credentials | User is authenticated and reaches the application | Not Executed |
| TC05 | Login | Log in with an incorrect password or unknown email | Login is rejected with an appropriate error | Not Executed |
| TC06 | AI Query | Submit a valid question in the AI Playground | A response is displayed and the query is recorded | Not Executed |
| TC07 | AI Query | Submit an empty question | Submission is prevented or a validation message appears; no successful response is recorded | Not Executed |
| TC08 | AI Query | Receive an AI-generated response for a cache MISS | Configured provider response is displayed and query details are recorded | Not Executed |
| TC09 | Cache | Submit a new question in the current namespace | Cache MISS is reported and the request is sent to a configured provider | Not Executed |
| TC10 | Cache | Repeat the exact same question in the same namespace | Cache HIT is reported and the cached response is returned | Not Executed |
| TC11 | Cache | Submit a semantically similar paraphrase | HIT if similarity meets the configured threshold; otherwise MISS and provider response | Not Executed |
| TC12 | Query History | Open history after submitting multiple queries | Previous queries for the signed-in user are listed | Not Executed |
| TC13 | Query History | Inspect a history entry | Prompt, response, and available cache/provider details match the query | Not Executed |
| TC14 | Query History | Sign in as a different user and open history | The other user's query records are not visible | Not Executed |
| TC15 | Analytics | Compare total query count with recorded activity | Dashboard total reflects the queries in its aggregation scope | Not Executed |
| TC16 | Analytics | Compare HIT and MISS statistics with query history | HIT and MISS totals reflect recorded outcomes in the same scope | Not Executed |

## Notes

- Keep every status as `Not Executed` until the corresponding check has actually been performed and its result verified.
- Results can depend on a running application, configured database and Redis services, a valid AI provider configuration, and the selected user namespace.
- Do not include passwords, API keys, JWT secrets, or `.env` contents in this document.
