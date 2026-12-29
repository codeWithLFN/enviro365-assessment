# Enviro365 Investments

A junior full-stack technical assessment project for Enviro365 Investments. The application allows investors to view their portfolios, submit withdrawal notices, review withdrawal history and export filtered CSV statements.

Built with Java 21, Spring Boot, H2 and a responsive HTML/Tailwind CSS frontend. It demonstrates REST API design, layered architecture, business-rule validation, transactional persistence and automated testing.

![Portfolio dashboard](pic/1.png)

> **Demo only.** This application has no authentication or per-investor authorization. Use synthetic data on localhost only; do not expose it publicly or connect it to customer records. CORS is not access control.

## Features

### Backend

- Investor portfolio and product balances.
- Withdrawal notices that enforce positive currency amounts, available balance, a 90% limit and a minimum age of 65 (inclusive) for retirement products.
- Transactional balance update and notice creation; a pessimistic row lock serializes withdrawals on the same product.
- Database-backed withdrawal history, filtered by investor ID.
- CSV statements with optional investor, product, status and inclusive ISO date filters; CSV escaping and spreadsheet formula protection.
- DTO-based responses, global exception handling and field-level validation.

### Frontend

- Load an investor portfolio and display product balances in a responsive table.
- Submit withdrawal notices and display validation or business-rule errors.
- Refresh the product balance and withdrawal history after a successful submission.
- Filter CSV downloads by date range and withdrawal status.

## Business rules

| Rule | Behavior |
| --- | --- |
| Retirement eligibility | Investors aged 65 or older may withdraw from retirement products; age 65 is inclusive. |
| Available balance | A withdrawal cannot exceed the current product balance. |
| Withdrawal limit | A withdrawal cannot exceed 90% of the available balance. |
| Currency amount | Positive amount with at most two decimal places. |
| Consistency | The balance update and pending notice are committed together in a transaction; the product row is locked during processing. |

The earlier age-boundary bug and missing date-filter logic are corrected in the hardening branch. These are assessment-specific business rules, not a statement of actual retirement-fund law.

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

## Project structure

```text
backend/
├── src/main/java/com/enviro/assessment/junior/lufunonemudzivhadi/
│   ├── config/          # CORS configuration
│   ├── controller/      # HTTP endpoints
│   ├── dto/             # Request and response contracts
│   ├── exception/       # Centralized API error handling
│   ├── model/           # JPA entities and enums
│   ├── repository/      # Database access
│   └── service/         # Business rules and transactions
├── src/main/resources/  # Application settings and sample data
├── src/test/            # Integration and validation tests
├── Dockerfile
└── pom.xml
frontend/
├── index.html
└── app.js
.github/workflows/ci.yml
docs/openapi.yml
pic/                    # Application screenshots
```

## Run locally

### Prerequisites

- JDK 21
- Git
- Python 3 or VS Code Live Server (to serve the frontend)
- Internet access on the first Maven wrapper run and for the Tailwind CDN

### 1. Clone and run the backend

```bash
git clone https://github.com/codeWithLFN/enviro365-assessment.git
cd enviro365-assessment/backend
sh mvnw spring-boot:run
```

On Windows, run `mvnw.cmd spring-boot:run` instead. The API listens on port 8080.

### 2. Serve the frontend

In a separate terminal, run from the repository root:

```bash
python -m http.server 5500 --directory frontend
```

Open http://localhost:5500. The dashboard loads Tailwind from a CDN. Load investor 1 (products 1 and 2) or investor 2 (product 3). Use product 2 to test an ordinary withdrawal and product 3 to test a retirement withdrawal. Data is seeded on each backend startup and discarded on shutdown. The H2 console is disabled by default.

### 3. Try the demo

| Investor ID | Product ID | Product | Initial balance |
| --- | --- | --- | ---: |
| 1 | 1 | Retirement Annuity Fund | R50,000.00 |
| 1 | 2 | Tax Free Savings Account | R15,000.00 |
| 2 | 3 | Retirement Preservation Fund | R120,000.00 |

Load investor 1 and withdraw R1,000 from product 2 to see the balance drop to R14,000. Product 1 demonstrates the retirement age restriction. Use the History and Export tabs to review the recorded notice.

### Configuration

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

### Example successful withdrawal

`POST /api/v1/portfolio/withdrawals` with product 2 and amount 1000.00 returns HTTP 201. An illustrative response against freshly seeded data is:

```json
{
  "withdrawalId": 1,
  "productId": 2,
  "productName": "Tax Free Savings Account",
  "amount": 1000.00,
  "status": "PENDING",
  "noticeDate": "2026-12-29",
  "remainingBalance": 14000.00
}
```

The notice ID and date depend on the actual request. The withdrawal returns the notice ID, product, amount, date, `PENDING` status and remaining balance. A pending notice immediately reduces the available balance in this assessment's simplified workflow. Approval, rejection and refund workflows are not implemented.

### CSV export

Date filters use `YYYY-MM-DD` and include both boundary dates; invalid dates, reversed ranges and unknown statuses return HTTP 400. Status values are PENDING, APPROVED and REJECTED (case-insensitive). The CSV includes the notice date.

### API error handling

Business-rule errors and invalid inputs return HTTP 400; unexpected errors return a generic HTTP 500 without exposing stack traces. Example validation error (HTTP 400):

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

### Assessment coverage

- Global exception handling with structured validation errors.
- Request/response DTO layer.
- Server-side input validation and frontend form validation.
- H2-backed persistence, REST APIs, withdrawal rules and CSV filtering.

## Production-readiness roadmap

This is an assessment application, not a production financial service. Before a real deployment, implement authentication, per-investor authorization, audited approval/rejection and idempotency, database migrations and a persistent database (such as PostgreSQL), secrets management, pagination/streaming for large reports, monitoring, and end-to-end/concurrency tests. H2 remains the default to meet the assessment. No personal data or passwords are required in the demo.

## Screenshots

Screenshots from the assessment UI are retained below; they may predate the latest frontend improvements.

| Withdrawal workflow | Additional withdrawal view |
| --- | --- |
| ![Withdrawal form](pic/6.png) | ![Additional withdrawal view](pic/6%20(2).png) |

| History / export view | Validation / error view |
| --- | --- |
| ![History or export screen](pic/4.png) | ![Validation or error screen](pic/5.png) |

## AI usage disclosure

The original assessment permits AI-assisted development and asks candidates to disclose usage and explain generated code. This portfolio hardening pass used ChatGPT to review and modify the implementation, write regression tests, and update documentation and CI. Earlier AI usage should be confirmed separately by the candidate. Review the changes and run the test suite before submitting or presenting them.
