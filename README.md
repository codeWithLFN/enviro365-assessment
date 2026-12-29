# Enviro365 Investments — junior full-stack assessment

A demo investment portfolio and withdrawal-management system built with Java 21, Spring Boot, H2, HTML, Tailwind CSS and vanilla JavaScript. Retains the original assessment requirements while adding regression coverage and safer defaults.

![Portfolio dashboard](pic/1.png)

> **Demo only.** This application has no authentication or per-investor authorization. Use synthetic data on localhost only; do not expose it publicly or connect it to customer records. CORS is not access control.

## Features

- Investor portfolio and product balances.
- Withdrawal notices that enforce positive currency amounts, available balance, a 90% limit and a minimum age of 65 (inclusive) for retirement products.
- Transactional balance update and notice creation; a pessimistic row lock serializes withdrawals on the same product.
- Database-backed withdrawal history, scoped by investor ID; updated balances immediately after a successful withdrawal.
- CSV statements with optional investor, product, status and inclusive ISO date filters; CSV escaping and spreadsheet formula protection.
- Field-level validation errors, developer-friendly configuration and automated regression tests.

## Architecture

```mermaid
flowchart LR
  UI[HTML / JavaScript dashboard] -->|HTTP JSON / CSV| Web[Spring MVC controllers]
  Web --> Service[Portfolio / Withdrawal / Statement services]
  Service --> Repo[Spring Data JPA repositories]
  Repo --> DB[(H2 demo database)]
```

| Layer | Technology |
| --- | --- |
| Frontend | HTML, Tailwind CSS, vanilla JavaScript |
| Backend | Java 21, Spring Boot 4.0.6, Spring MVC, Jakarta Validation |
| Persistence | Spring Data JPA / Hibernate, in-memory H2 |
| Build & checks | Maven wrapper, JUnit, Mockito, AssertJ, MockMvc, GitHub Actions |

## Run locally

Install JDK 21 and Git. From the repository root:

```bash
cd backend
sh mvnw spring-boot:run
```

On Windows, run `mvnw.cmd spring-boot:run` instead. The API listens on port 8080.

In a separate terminal, run the frontend from the repository root:

```bash
python -m http.server 5500 --directory frontend
```

Open http://localhost:5500. The dashboard loads Tailwind from a CDN. Load investor 1 (products 1 and 2) or investor 2 (product 3). Use product 2 to test an ordinary withdrawal and product 3 to test a retirement withdrawal. Data is seeded on each backend startup and discarded on shutdown. The H2 console is disabled by default.

The application allows frontend origins `http://localhost:5500` and `http://127.0.0.1:5500`. Override the comma-separated origins using `APP_CORS_ALLOWED_ORIGINS` when needed. The frontend API base is defined in `frontend/app.js`.

### Docker (local demo)

```bash
docker build -t enviro365-demo backend
docker run --rm -p 127.0.0.1:8080:8080 enviro365-demo
```

Run the static frontend as above. The image builds the Java app in a separate stage and runs the jar as a non-root user. The H2 data still resets on restart.

## API reference

All endpoints are under `/api/v1`. See [OpenAPI contract](docs/openapi.yml) for a machine-readable API description (import into an OpenAPI viewer; no Swagger UI runtime is installed).

| Method | Route | Description |
| --- | --- | --- |
| GET | `/portfolio/{investorId}` | Investor and investment products |
| GET | `/portfolio/{investorId}/withdrawals` | Stored withdrawal history, newest first |
| POST | `/portfolio/withdrawals` | Submit withdrawal; HTTP 201 |
| GET | `/statements/export` | CSV export; optional investorId, productId, status, fromDate, toDate |

For example:

```bash
curl http://localhost:8080/api/v1/portfolio/1

curl -X POST http://localhost:8080/api/v1/portfolio/withdrawals \
  -H 'Content-Type: application/json' \
  -d '{"productId":2,"amount":1000.00}'

curl http://localhost:8080/api/v1/portfolio/1/withdrawals

curl -o statements.csv 'http://localhost:8080/api/v1/statements/export?investorId=1&status=PENDING&fromDate=2026-01-01&toDate=2026-12-31'
```

The withdrawal returns the notice ID, product, amount, date, `PENDING` status and remaining balance. A pending notice immediately reduces the available balance in this assessment's simplified workflow. Approval, rejection and refund workflows are not implemented.

Date filters use `YYYY-MM-DD` and include both boundary dates; invalid dates, reversed ranges and unknown statuses return HTTP 400. Status values are PENDING, APPROVED and REJECTED (case-insensitive). The CSV includes the notice date.

Example validation error (HTTP 400):

```json
{
  "message": "Validation failed",
  "errors": {
    "amount": "amount must be a positive value"
  }
}
```

## Tests

```bash
cd backend
sh mvnw verify
```

The suite includes the original application-context check, plus H2 integration tests for withdrawal boundaries, investor-specific history, combined CSV date/status/investor/product filters and invalid dates/statuses, and MockMvc tests for malformed and invalid requests. CI runs Maven verify and checks frontend JavaScript syntax on pushes and pull requests.

## Production-readiness roadmap

This is a portfolio hardening pass, not a production financial service. Before a real deployment, implement authentication, per-investor authorization, audited approval/rejection and idempotency, database migrations and a persistent database (such as PostgreSQL), secrets management, pagination/streaming for large reports, monitoring, and end-to-end/concurrency tests. H2 remains the default to meet the assessment. No personal data or passwords are required in the demo.

## Screenshots

| Withdrawal | History |
| --- | --- |
| ![Withdrawal form](pic/6.png) | ![History view](pic/4.png) |

![Export and error handling](pic/5.png)

## AI usage disclosure

The original assessment permits AI-assisted development and asks candidates to disclose usage and explain generated code. This portfolio hardening pass used ChatGPT to review and modify the implementation, write regression tests, and update documentation and CI. Earlier AI usage should be confirmed separately by the candidate. Review the changes and run the test suite before submitting or presenting them.
