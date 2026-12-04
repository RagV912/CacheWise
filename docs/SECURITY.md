# Security Notes

- Passwords are stored as BCrypt hashes; plaintext passwords are never persisted.
- JWT signing uses a Base64 secret supplied by environment variable. Use a cryptographically random secret of at least 32 bytes.
- JWT authentication is stateless. Tokens are held in browser `sessionStorage` and cleared on logout or a 401 response.
- Registration assigns `USER` on the server; clients cannot choose their role.
- The authenticated principal supplies the owner identity for query, history, and analytics operations.
- Redis cache namespaces for public accounts are derived from a SHA-256 digest of the authenticated username plus the requested workspace namespace.
- Actuator exposes health only; health details are hidden.
- `.env` is ignored by Git. Never commit API keys, database passwords, or JWT secrets.
- For production, add HTTPS, email verification, password reset, rate limiting / abuse protection, key rotation, and a managed secrets store. These are not represented as completed features in this capstone patch.
