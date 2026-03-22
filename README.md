# Order Management API

## Overview
This service exposes a minimal, production-ready order creation API for an e-commerce platform.
It selects a single warehouse that can fulfill the entire order, picks the closest one to the
shipping address, reserves stock, charges payment (mocked), and persists the order.

**Endpoint:** `POST /orders`

## Stack
- Java 21
- Spring Boot 3 (WebFlux)
- PostgreSQL + Spring Data R2DBC
- Liquibase (schema migrations)
- Gradle

## Architecture
Hexagonal (Ports & Adapters).
- `domain`: pure Java models + ports
- `application`: orchestration/use cases
- `infrastructure`: adapters for HTTP, DB (R2DBC), payment, and geocoding

## Order Flow
1. Normalize duplicate items (merge quantities by `productId`).
2. Geocode the shipping address (mocked, deterministic).
3. Find warehouses with sufficient stock for all items (single SQL with `HAVING`).
4. Select the closest warehouse via Haversine distance.
5. Reserve stock with optimistic locking + retry.
6. Persist a **PENDING** order + items.
7. Charge payment (mocked).
8. If payment succeeds: update order to **CONFIRMED** with payment transaction id.
9. If payment fails: update order to **PAYMENT_FAILED**, release stock, return `402`.
10. If any non-payment error occurs after reservation and before payment succeeds: release stock.

## Error Mapping
- `400` Bad Request — validation errors
- `402` Payment Required — payment declined or failed
- `409` Conflict — optimistic lock failure on stock reservation
- `422` Unprocessable Entity — no warehouse can fulfill the order
- `500` Internal Server Error — unexpected failures

## Local Run
1. Start Postgres:
   ```bash
   docker-compose up -d
   ```
2. Run the app:
   ```bash
   ./gradlew bootRun
   ```

## Seed Data (Optional)
A sample dataset is provided at `tests/seed-data.sql` to make manual testing easier.

Example (Postgres container from `docker-compose`):
```bash
psql -h localhost -p 5433 -U orders -d orders_db -f tests/seed-data.sql
```

## Manual Test Set
See `tests/order-api.http` for runnable HTTP requests (happy path, payment failure, insufficient stock, etc.).

## Automated Tests
Run unit tests:
```bash
./gradlew test
```

## API Contract
**Request**
```json
{
  "customer": {
    "id": "uuid",
    "name": "Jane Doe",
    "creditCardNumber": "4111111111111111"
  },
  "shippingAddress": {
    "street": "123 Main St",
    "city": "New York",
    "country": "US",
    "zip": "10001"
  },
  "items": [
    { "productId": "uuid", "quantity": 2 },
    { "productId": "uuid", "quantity": 1 }
  ]
}
```

**Response 201**
```json
{
  "orderId": "uuid",
  "status": "CONFIRMED",
  "warehouseId": "uuid",
  "totalAmount": 99.99,
  "currency": "USD",
  "paymentTransactionId": "txn_abc123",
  "createdAt": "2026-03-22T10:00:00Z"
}
```

## Notes / Trade-offs
- The payment gateway and geocoding are mocked by design.
- Idempotency keys are not implemented (out of scope for this assignment).
- Reactive flow is end-to-end (WebFlux + R2DBC) to handle high concurrency efficiently.
