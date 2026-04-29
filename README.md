# Wallet API

A REST API for wallet operations (deposit/withdraw) built with Spring Boot 3, PostgreSQL, Liquibase, and Docker.

## Tech Stack

- Java 17 + Spring Boot 3.2
- PostgreSQL 16
- Liquibase (DB migrations)
- Docker + Docker Compose

## Quick Start

```bash
# 1. Clone the repo
git clone <your-repo-url>
cd wallet-api

# 2. Copy and edit config (optional — defaults work out of the box)
cp .env.example .env

# 3. Start everything
docker compose up --build
```

The API will be available at `http://localhost:8080`.

## Configuration

All settings can be changed in `.env` **without rebuilding** the containers:

| Variable        | Default        | Description                  |
|-----------------|----------------|------------------------------|
| POSTGRES_DB     | walletdb       | Database name                |
| POSTGRES_USER   | wallet_user    | DB username                  |
| POSTGRES_PASSWORD | wallet_pass  | DB password                  |
| DB_PORT         | 5432           | Exposed Postgres port        |
| DB_POOL_SIZE    | 20             | HikariCP connection pool     |
| SERVER_PORT     | 8080           | App HTTP port                |
| LOG_LEVEL       | INFO           | Logging level (DEBUG/INFO)   |
| SHOW_SQL        | false          | Log SQL queries              |

After editing `.env`:
```bash
docker compose up -d   # no --build needed
```

## API Endpoints

### POST /api/v1/wallet

Deposit or withdraw from a wallet.

```json
POST /api/v1/wallet
Content-Type: application/json

{
  "walletId": "550e8400-e29b-41d4-a716-446655440000",
  "operationType": "DEPOSIT",
  "amount": 1000
}
```

`operationType` can be `DEPOSIT` or `WITHDRAW`.

**Responses:**

| Status | Meaning                        |
|--------|--------------------------------|
| 200    | Operation successful           |
| 400    | Invalid JSON or missing fields |
| 404    | Wallet not found               |
| 422    | Insufficient funds             |

### GET /api/v1/wallets/{walletId}

Get current balance.

```
GET /api/v1/wallets/550e8400-e29b-41d4-a716-446655440000
```

```json
{
  "walletId": "550e8400-e29b-41d4-a716-446655440000",
  "balance": 1000.0000
}
```

## Error Response Format

All errors follow this structure:

```json
{
  "error": "WALLET_NOT_FOUND",
  "message": "Wallet not found: 550e8400-..."
}
```

## Seed Data

Two wallets are created automatically by Liquibase migrations:

| UUID                                   | Balance  |
|----------------------------------------|----------|
| `550e8400-e29b-41d4-a716-446655440000` | 1000.00  |
| `550e8400-e29b-41d4-a716-446655440001` | 5000.00  |

## Running Tests

```bash
mvn test
```

Tests use an H2 in-memory database and cover all endpoints, validations, and error cases.

## Concurrency Design

This service is designed for **1000 RPS per wallet** without data corruption:

- **Pessimistic Write Lock** (`SELECT ... FOR UPDATE`) on each wallet row during operations — ensures no two transactions can modify the same wallet simultaneously.
- **SERIALIZABLE isolation** — prevents phantom reads and lost updates.
- **HikariCP** connection pool (configurable) to handle burst traffic.
- **`@Version` optimistic lock field** as an additional safeguard.

No request is dropped — lock waiters queue at the DB level and are processed in order.
