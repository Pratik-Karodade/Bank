# Calderbridge Bank – Customer Onboarding

Branch/customer onboarding app with customer and admin logins, statements, transfers, and bank-wide account/card/loan views. **backend/** (Spring Boot 3.5, Java 21, H2) and **frontend/** (React 19, Vite, TypeScript) are separate projects.
Spec: [docs/specs/customer-onboarding.md](docs/specs/customer-onboarding.md).

## Run

```bash
# Terminal 1 – API on :8081 (in-memory H2, re-seeded with synthetic data on each start)
cd backend && mvn spring-boot:run

# Terminal 2 – UI on http://localhost:5173 (proxies /api to :8081)
cd frontend && npm ci && npm run dev
```

If port 8081 is busy: `SERVER_PORT=8082 mvn spring-boot:run` and `API_TARGET=http://localhost:8082 npm run dev`.

Swagger UI: http://localhost:8081/swagger-ui.html

## Logins

Two portals on the same sign-in page (**Customer login** / **Admin login**). The account's stored role must match the portal chosen.

| Role | Demo usernames | Can do |
|---|---|---|
| Customer (`USER`) | `user1`..`user5` (customers CUST-00001..00005) | See own accounts, statements, transfer money (debit/credit), full transaction history, use the help chatbot, chat live with staff |
| Admin (`ADMIN`) | `admin` | See **all** accounts, cards, loans, customers and transactions (read-only), and answer customers in the **Support chat** inbox |

Demo users are created on first start. Set the passwords with `BANK_ADMIN_PASSWORD` and `BANK_DEMO_USER_PASSWORD`; if unset, random passwords are generated and printed once in the backend log (`No password configured for ... generated one`). Nothing is committed.

## Configuration (environment variables)

| Variable | Default | Meaning |
|---|---|---|
| `BANK_ADMIN_PASSWORD` | random, logged | Password of `admin` (only applied when the user table is empty) |
| `BANK_DEMO_USER_PASSWORD` | random, logged | Password of `user1..user5` |
| `BANK_COOKIE_SECURE` | `false` | Set `true` behind HTTPS so the session cookie is Secure |
| `H2_URL` | `jdbc:h2:mem:calderbridge;DB_CLOSE_DELAY=-1` | Use `jdbc:h2:file:./data/calderbridge` to persist (Flyway seed only applies once) |
| `SERVER_PORT` | `8081` | API port |

Security: cookie session (HttpOnly, SameSite=Lax, 15 min idle), CSRF token on all writes, BCrypt passwords, 5 failed logins per username blocks it for 15 min (in-memory). `/api/me/**` is USER only, everything else under `/api` is ADMIN only.

## Test / build

```bash
cd backend && mvn verify            # unit + full-stack tests on H2
cd frontend && npm run build        # typecheck + production bundle
```
