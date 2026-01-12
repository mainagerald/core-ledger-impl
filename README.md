# Ledger Service

A Spring Boot service that implements a double-entry ledger as the foundation for loan operations and financial reporting.

## Core Features
- **Chart of Accounts**: hierarchical accounts
- **Double-entry journal entries**: validated invariants
- **Idempotency**: prevents duplicate postings
- **Transaction reversal**: creates a compensating journal entry
- **Loan lifecycle endpoints**: create, disburse, repay, write-off (backed by ledger postings)
- **Reporting**: trial balance, balance sheet, account transaction history, loan aging
- **Balances**: current + historical balances

## Implementation Approach (high level)
- **Schema & migrations**: PostgreSQL schema managed by **Liquibase** (`src/main/resources/db/changelog/*`).
- **Ledger integrity**: transactions are persisted as `journal_entries` + `ledger_lines` and validated before write (double-entry rules).
- **Idempotency**: `journal_entries.idempotency_key` is unique; duplicates return the original transaction.
- **Reversals**: reversals are modeled as new journal entries with offsetting lines, maintaining an audit trail.
- **Balances**: balances are derived from ledger lines (sum of debits minus credits). Historical balance-as-of queries support snapshots + delta to avoid full-history scans when snapshots exist.

## Authentication
This API uses **HTTP Basic Auth**.

- Username: `admin`
- Password: `adminPassword`

Swagger/OpenAPI is accessible without auth:
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI: `http://localhost:8080/v3/api-docs`

All `/api/v1/**` endpoints require auth (otherwise you’ll get `401 Unauthorized`).

## How to Run
## Quick Start
From the `ledger/` directory on (Unix laptop):

```bash
chmod +x start.sh
./start.sh
```


Manually:
```bash
docker-compose up -d
sleep 5
./mvnw spring-boot:run
```

### 1. Configure PostgreSQL (Optional)
Update `src/main/resources/application.yaml` if needed:
- `spring.datasource.url`: `jdbc:postgresql://localhost:5432/ledger`
- `spring.datasource.username`: `ledger_user`
- `spring.datasource.password`: `ledger_password`

Liquibase migrations run automatically on startup.

### 2. Build + run
From the `ledger/` directory:

```bash
./mvnw clean test
./mvnw spring-boot:run
```

Base URL: `http://localhost:8080/api/v1`

## Sample curl
All samples below include HTTP Basic auth: `-u admin:adminPassword`.

### 1. Get a seeded account by code
```bash
curl -u admin:adminPassword -sS "http://localhost:8080/api/v1/accounts/code/1111"
```

### 2. Create an account
```bash
curl -u admin:adminPassword -sS -X POST "http://localhost:8080/api/v1/accounts" \
  -H "Content-Type: application/json" \
  -d '{
    "code": "9999",
    "name": "Test Cash",
    "accountType": "ASSET",
    "currency": "KES",
    "parentCode": "1110"
  }'
```

### 3. Post a journal entry (double-entry)
```bash
curl -u admin:adminPassword -sS -X POST "http://localhost:8080/api/v1/journal-entries" \
  -H "Content-Type: application/json" \
  -d '{
    "idempotencyKey": "je-demo-001",
    "description": "Demo transfer",
    "entries": [
      {"accountCode": "1111", "debit": 100.00, "credit": 0.00},
      {"accountCode": "1200", "debit": 0.00, "credit": 100.00}
    ]
  }'
```

### Error case: unbalanced journal entry
This should return `400 Bad Request`.
```bash
curl -u admin:adminPassword -sS -X POST "http://localhost:8080/api/v1/journal-entries" \
  -H "Content-Type: application/json" \
  -d '{
    "idempotencyKey": "je-error-unbalanced-001",
    "description": "Intentional unbalanced entry",
    "entries": [
      {"accountCode": "1111", "debit": 100.00, "credit": 0.00},
      {"accountCode": "1200", "debit": 0.00, "credit": 50.00}
    ]
  }'
```

### 4. Create + disburse a loan
```bash
curl -u admin:adminPassword -sS -X POST "http://localhost:8080/api/v1/loans" \
  -H "Content-Type: application/json" \
  -d '{
    "loanNumber": "LOAN-001",
    "borrowerId": "BORROWER-123",
    "principalAmount": 10000.00,
    "currency": "KES",
    "interestRate": 15.00,
    "dueDate": "2026-02-12"
  }'

curl -u admin:adminPassword -sS -X POST "http://localhost:8080/api/v1/loans/<LOAN_ID>/disburse" \
  -H "Content-Type: application/json" \
  -d '{
    "idempotencyKey": "disbursement-LOAN-001",
    "cashAccountCode": "1111",
    "loansReceivableAccountCode": "1200",
    "feeIncomeAccountCode": "4200",
    "originationFee": 500.00
  }'
```
