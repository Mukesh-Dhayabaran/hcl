# Assignment 7 — Spring Security and JWT

Java 21 / Spring Boot 3 REST API demonstrating BCrypt password storage, stateless HS256 JWT authentication, and `ADMIN` / `STUDENT` authorization. The project fails at startup if `APP_JWT_SECRET` is absent or not valid Base64 encoding of at least 32 random bytes. Never put the secret in source control or share it.

## Run with H2

In PowerShell, create a fresh 256-bit secret in the current shell and run the app:

```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:APP_JWT_SECRET = [Convert]::ToBase64String($bytes)
mvn spring-boot:run
```

H2 is in-memory by default. The H2 web console is disabled by default. To use it for local development only, keep the application bound to localhost by activating the `local` profile; do not activate that profile on a shared or deployed server:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'local'
mvn spring-boot:run
```

Then visit `http://127.0.0.1:8080/h2-console` with JDBC URL `jdbc:h2:mem:assignment7`, username `sa`, and an empty password. The `local` profile binds the server to `127.0.0.1`; never expose the console on a network.

## Run with MySQL

Create the `assignment7` database and a dedicated least-privilege database user. Set secrets/configuration outside source control:

```powershell
$env:APP_JWT_SECRET = '<fresh-base64-encoded-random-secret-of-at-least-32-bytes>'
$env:DB_URL = 'jdbc:mysql://localhost:3306/assignment7'
$env:DB_USERNAME = '<database-user>'
$env:DB_PASSWORD = '<database-password>'
$env:SPRING_PROFILES_ACTIVE = 'mysql'
mvn spring-boot:run
```

## API and authorization

| Method and path | Access | Behavior |
|---|---|---|
| `GET /api/public/hello` | Public | Greeting |
| `POST /api/auth/register` | Public | Creates a `STUDENT`; client role fields are ignored |
| `POST /api/auth/login` | Public | Validates credentials and returns a signed access token |
| `GET /api/student/profile` | `STUDENT` | Requires `Authorization: Bearer <token>` |
| `GET /api/admin/dashboard` | `ADMIN` | Requires `Authorization: Bearer <token>` |

### Authentication flow

```mermaid
sequenceDiagram
	participant C as Client
	participant A as Auth API
	participant D as User DB
	participant S as Spring Security / JWT
	C->>A: POST /api/auth/register (username, password)
	A->>D: Store BCrypt hash with fixed STUDENT role
	C->>A: POST /api/auth/login (credentials)
	A->>D: Load user and BCrypt password check
	A-->>C: Signed HS256 JWT (subject, roles, iat, exp)
	C->>S: Protected request + Bearer JWT
	S->>S: Verify HS256 signature and exp; map roles to ROLE_*
	S-->>C: 200 allowed, 401 missing/invalid token, or 403 insufficient role
```

The JWT's `roles` claim carries `STUDENT` or `ADMIN`; Spring's JWT authority converter prefixes each with `ROLE_`, matching the access rules. The decoder only accepts HS256 and rejects invalid signatures and expired `exp` claims. Tokens expire after 3600 seconds. A role change does not alter an already issued token; log in again to receive a token with the new role. Logout/revocation is not implemented: a stolen token remains usable until expiry. There is deliberately no refresh-token endpoint. Long-lived refresh tokens need secure storage, rotation, theft detection and revocation; adding one without those controls increases risk.

## Local test ADMIN account

Public registration always creates a `STUDENT`. Never accept a role from a request or expose a public role-promotion endpoint. For an isolated local exercise using the in-memory H2 database, register a test account, promote it directly in the local H2 console, and log in again:

```sql
UPDATE app_users SET role = 'ADMIN' WHERE username = 'your-test-username';
```

Use only a throwaway test account and local database; do not use this SQL workflow on a shared or production database. After promotion, login returns an ADMIN claim in the new JWT.

## Endpoint testing checklist

With the app running locally, register and log in (PowerShell example):

```powershell
$registration = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/register `
  -ContentType 'application/json' -Body '{"username":"student-demo","password":"Student-demo-123"}'
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login `
  -ContentType 'application/json' -Body '{"username":"student-demo","password":"Student-demo-123"}'
$token = $login.accessToken
Invoke-RestMethod -Uri http://localhost:8080/api/student/profile -Headers @{ Authorization = "Bearer $token" }
```

Then verify these expected results (use a fresh test database/account if repeating registration):

1. `GET /api/public/hello` without a token → **200**.
2. `POST /api/auth/register` with valid input → **201**, role `STUDENT`; including `"role":"ADMIN"` still yields `STUDENT`.
3. `GET /api/student/profile` without a token → **401**; with the student token → **200**.
4. `GET /api/admin/dashboard` without a token → **401**; with the student token → **403**.
5. Malformed, expired, or signature-tampered bearer JWT → **401**.
6. After local DB promotion and a new login, the ADMIN token at `/api/admin/dashboard` → **200**.
7. Incorrect login password → **401** with a generic message; database password column contains a BCrypt hash, not the input password.

For all automated checks:

```powershell
mvn clean verify
```

Tests use isolated in-memory H2 data and a test-only signing key.

## Security review and limitations

### Dependency audit (December 21, 2026)

The dependency-managed stack was advanced from Spring Boot 3.4.4 to 3.5.16, and Tomcat 10.1.63 / Jackson 2.21.7 were selected after checking published artifacts and scanning the resolved versions. The scan found no known CVEs for Spring Security 6.5.11, Tomcat 10.1.63, Jackson 2.21.7, H2 2.3.232, or MySQL Connector/J 9.7.0. It reports two unresolved Spring Framework 6.2.19 advisories: CVE-2026-47884 requires an XSLT view configuration, and CVE-2026-47890 requires SSE view-fragment rendering. This application has neither; those specific exploit preconditions are absent from the inspected routes. Recheck when Spring publishes a fixed 6.2.x release.

1. **High — rate limiting / registration abuse not implemented.** Public registration and login can be automated for account spam or password guessing. Add gateway/application rate limits, monitoring, and abuse controls before public deployment.
2. **High — HS256 is a shared-secret design.** Any verifier holding the signing key can also mint tokens. Supply a random secret via a secret manager/environment injection, rotate it, and consider asymmetric signing when issuer and verifiers are separate. A missing secret now fails startup.
3. **High in production — schema is managed by `ddl-auto: update`.** Automatic schema changes are convenient for this exercise but are not a controlled migration/rollback process. Use versioned migrations and `validate`/`none` in deployed environments.
4. **Medium — no token revocation/logout.** Stateless access JWTs cannot be invalidated here before expiry. Keep expiry short and use a denylist or versioned-token strategy only if early revocation is required.
5. **Medium — no account lockout or adaptive abuse defense.** BCrypt protects stored passwords, but does not stop online guessing. Add carefully designed throttling, alerting, and recovery procedures; permanent lockout alone can be abused for denial of service.
6. **High if exposed — H2 console.** It provides direct database access and is unsafe to expose. It is now disabled by default; the `local` profile enables it only while binding to loopback.
7. **High in transit — HTTPS is not configured in the app.** Deploy behind TLS termination and require HTTPS so passwords and bearer tokens cannot be intercepted. Do not send tokens over plain HTTP outside loopback development.
8. **Medium — MySQL profile uses `ddl-auto: update` and blank-password fallback.** Provide a dedicated least-privilege database account and explicit credentials; replace schema update with migration-managed schema before deployment.
9. **Feature limitation — no refresh tokens.** This is intentional for the assignment. If introduced later, require rotation, replay detection, revocation, and secure client-side storage; do not keep refresh tokens in browser local storage.

Validation errors return client-facing messages; authentication errors use a generic message. Do not add request-body, password, Authorization-header, or JWT logging. Review deployment logging, TLS, backups and secret rotation before handling real user data.


