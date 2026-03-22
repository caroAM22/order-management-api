# Design: Implement Order Management API

## Technical Approach

API REST reactiva con un único endpoint `POST /orders`. Arquitectura hexagonal estricta:
el dominio no conoce Spring, HTTP, ni R2DBC. Todo fluye como `Mono`/`Flux` (Project Reactor).
El caso de uso orquesta: geocoding → selección de warehouse → reserva de stock → pago → persistencia.

**Stack:** Java 21 · Spring WebFlux · Spring Data R2DBC · PostgreSQL · Gradle

---

## Architecture Decisions

### Decision: Hexagonal (Ports & Adapters)
**Choice:** Tres capas — `domain`, `application`, `infrastructure`
**Rationale:** El dominio permanece puro (POJOs + interfaces). Los adaptadores son intercambiables
sin tocar la lógica de negocio. Facilita reemplazar los mocks de pago/geocoding por implementaciones reales.
**Alternativa descartada:** Layered architecture — acopla la lógica de negocio al framework.

### Decision: Reactive end-to-end (WebFlux + R2DBC)
**Choice:** Todo el stack no-bloqueante. DB access via R2DBC, HTTP via WebClient.
**Rationale:** Alta concurrencia con pocos threads. Bajo latency bajo carga. Alineado con requisito de producción con muchos usuarios.
**Alternativa descartada:** Spring MVC + JDBC — bloquea threads, no escala igual bajo carga.

### Decision: Warehouse selection en dos pasos
**Choice:** (1) SQL filtra warehouses con stock suficiente para TODOS los items; (2) Java calcula distancia Haversine y elige el más cercano.
**Rationale:** El SQL hace el trabajo pesado (índices, HAVING); el conjunto resultante es pequeño — calcular distancia en memoria es trivial y evita dependencia de PostGIS.
**Alternativa considerada:** PostGIS + `ST_Distance` en DB — más eficiente a escala masiva de warehouses, pero añade complejidad operacional. Dejar nota para futuro.

### Decision: Saga compensatoria para reserva de stock + pago
**Choice:** Reserve stock (DB) → call payment (external) → si falla, release stock (compensación).
**Rationale:** El pago es externo y no puede participar en una transacción DB. No hay two-phase commit disponible.
Flujo de compensación explícito en el caso de uso.
**Riesgo:** Si el proceso muere después del pago pero antes de guardar la orden → pago cobrado sin orden. Mitigado con idempotency key y proceso de reconciliación (fuera de scope aquí).

### Decision: Optimistic locking en inventario
**Choice:** Columna `version` en tabla `inventory`. El `UPDATE` incluye `WHERE version = :currentVersion`; si afecta 0 filas → retry (hasta 3 intentos con backoff).
**Rationale:** Múltiples órdenes concurrentes compiten por el mismo stock. Pessimistic lock bloquea; optimistic es más eficiente cuando la contención es baja-media.

### Decision: Idempotencia vía `X-Idempotency-Key`
**Choice:** Header opcional. Si existe: buscar en DB antes de procesar. Si ya hay resultado → devolverlo sin reejecutar.
**Rationale:** Protege contra double-submit del UI y reintentos de red. El pago no se cobra dos veces.

---

## Data Flow

```
POST /orders
  │
  ├─ OrderController            (infrastructure/input/rest)
  │    └─ deserializa CreateOrderRequest
  │    └─ valida (Bean Validation)
  │    └─ idempotency check ──► OrderRepository.findByIdempotencyKey()
  │                              si existe → return 200 cached
  │
  ├─ CreateOrderUseCase.execute(command)   (domain/port/input)
  │    implementado por CreateOrderService  (application)
  │
  ├─ GeocodingPort.geocode(address)        → Mono<Coordinates>   [mock]
  │
  ├─ WarehouseRepository.findEligible(items) → Flux<Warehouse>
  │    (SQL: warehouses que tienen stock suficiente para TODOS los items)
  │
  ├─ WarehouseSelectionService.selectClosest(warehouses, coordinates)
  │    → Warehouse  (Haversine distance, dominio puro)
  │    si Flux vacío → NoWarehouseAvailableException → 422
  │
  ├─ WarehouseRepository.reserveStock(warehouseId, items)   [optimistic lock + retry]
  │    → Mono<Void>
  │    si falla 3 intentos → InsufficientStockException → 409
  │
  ├─ PaymentPort.charge(creditCard, amount, description)    → Mono<PaymentResult>   [mock]
  │    si falla → WarehouseRepository.releaseStock(warehouseId, items) [compensación]
  │           → PaymentFailedException → 402
  │
  ├─ OrderRepository.save(order)           → Mono<Order>
  │
  └─ OrderController            → 201 Created + CreateOrderResponse
```

---

## Database Schema

```sql
-- Datos de referencia (gestionados por otros servicios, read-only aquí)
CREATE TABLE customers (
    id          UUID PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    email       VARCHAR(255) NOT NULL
);

CREATE TABLE products (
    id       UUID PRIMARY KEY,
    name     VARCHAR(255)   NOT NULL,
    price    DECIMAL(19, 4) NOT NULL,
    currency VARCHAR(3)     NOT NULL DEFAULT 'USD'
);

CREATE TABLE warehouses (
    id        UUID PRIMARY KEY,
    name      VARCHAR(255)   NOT NULL,
    latitude  DECIMAL(10, 8) NOT NULL,
    longitude DECIMAL(11, 8) NOT NULL
);

-- Stock por warehouse (optimistic locking via version)
CREATE TABLE inventory (
    id           UUID PRIMARY KEY,
    warehouse_id UUID    NOT NULL REFERENCES warehouses(id),
    product_id   UUID    NOT NULL REFERENCES products(id),
    quantity     INTEGER NOT NULL DEFAULT 0,
    version      INTEGER NOT NULL DEFAULT 0,
    UNIQUE (warehouse_id, product_id)
);
CREATE INDEX idx_inventory_warehouse ON inventory(warehouse_id);
CREATE INDEX idx_inventory_product   ON inventory(product_id);

-- Órdenes
CREATE TABLE orders (
    id                  UUID PRIMARY KEY,
    idempotency_key     VARCHAR(255) UNIQUE,
    customer_id         UUID           NOT NULL,
    customer_name       VARCHAR(255)   NOT NULL,
    shipping_street     VARCHAR(500)   NOT NULL,
    shipping_city       VARCHAR(255)   NOT NULL,
    shipping_country    VARCHAR(255)   NOT NULL,
    shipping_zip        VARCHAR(50),
    warehouse_id        UUID           NOT NULL REFERENCES warehouses(id),
    total_amount        DECIMAL(19, 4) NOT NULL,
    currency            VARCHAR(3)     NOT NULL DEFAULT 'USD',
    payment_tx_id       VARCHAR(255),
    status              VARCHAR(50)    NOT NULL,   -- CONFIRMED | PAYMENT_FAILED
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_orders_customer    ON orders(customer_id);
CREATE INDEX idx_orders_idempotency ON orders(idempotency_key) WHERE idempotency_key IS NOT NULL;

CREATE TABLE order_items (
    id           UUID PRIMARY KEY,
    order_id     UUID           NOT NULL REFERENCES orders(id),
    product_id   UUID           NOT NULL,
    product_name VARCHAR(255)   NOT NULL,
    quantity     INTEGER        NOT NULL,
    unit_price   DECIMAL(19, 4) NOT NULL,
    currency     VARCHAR(3)     NOT NULL DEFAULT 'USD'
);
CREATE INDEX idx_order_items_order ON order_items(order_id);
```

---

## File Changes

| File | Action | Description |
|------|--------|-------------|
| `build.gradle` | create | Spring WebFlux, R2DBC PostgreSQL, Validation, Flyway |
| `src/main/resources/application.yml` | create | Datasource R2DBC, server config |
| `src/main/resources/db/migration/V1__init.sql` | create | Schema completo (arriba) |
| **DOMAIN** | | |
| `domain/model/Order.java` | create | Agregado raíz. Estado: CONFIRMED / PAYMENT_FAILED |
| `domain/model/OrderItem.java` | create | Value object: productId, productName, quantity, unitPrice |
| `domain/model/ShippingAddress.java` | create | Value object: street, city, country, zip |
| `domain/model/Coordinates.java` | create | Value object: lat, lng |
| `domain/model/Warehouse.java` | create | id, name, coordinates |
| `domain/model/Money.java` | create | amount + currency |
| `domain/model/OrderStatus.java` | create | Enum: CONFIRMED, PAYMENT_FAILED |
| `domain/exception/NoWarehouseAvailableException.java` | create | Sin warehouse con stock suficiente |
| `domain/exception/PaymentFailedException.java` | create | Pago rechazado |
| `domain/exception/InsufficientStockException.java` | create | Race condition en reserva |
| `domain/service/WarehouseSelectionService.java` | create | Haversine distance, selectClosest() — sin dependencias externas |
| `domain/port/input/CreateOrderUseCase.java` | create | Interface: `Mono<Order> execute(CreateOrderCommand)` |
| `domain/port/output/OrderRepository.java` | create | Interface: save, findByIdempotencyKey |
| `domain/port/output/WarehouseRepository.java` | create | Interface: findEligible, reserveStock, releaseStock |
| `domain/port/output/GeocodingPort.java` | create | Interface: `Mono<Coordinates> geocode(ShippingAddress)` |
| `domain/port/output/PaymentPort.java` | create | Interface: `Mono<PaymentResult> charge(String cc, Money, String desc)` |
| **APPLICATION** | | |
| `application/command/CreateOrderCommand.java` | create | Input del caso de uso (datos ya validados) |
| `application/usecase/CreateOrderService.java` | create | Orquesta el flujo reactivo completo (saga) |
| **INFRASTRUCTURE — Input** | | |
| `infrastructure/input/rest/OrderController.java` | create | `@RestController POST /orders` |
| `infrastructure/input/rest/dto/CreateOrderRequest.java` | create | Request DTO + Bean Validation |
| `infrastructure/input/rest/dto/CreateOrderResponse.java` | create | Response DTO |
| `infrastructure/input/rest/dto/OrderItemRequest.java` | create | productId + quantity |
| `infrastructure/input/rest/mapper/OrderMapper.java` | create | Request → Command, Order → Response |
| `infrastructure/input/rest/GlobalExceptionHandler.java` | create | `@ControllerAdvice` — mapea excepciones a HTTP codes |
| **INFRASTRUCTURE — Output** | | |
| `infrastructure/output/persistence/OrderRepositoryAdapter.java` | create | Implementa `OrderRepository` vía R2DBC |
| `infrastructure/output/persistence/WarehouseRepositoryAdapter.java` | create | Implementa `WarehouseRepository`; SQL HAVING para eligibility |
| `infrastructure/output/persistence/entity/OrderEntity.java` | create | R2DBC entity |
| `infrastructure/output/persistence/entity/OrderItemEntity.java` | create | R2DBC entity |
| `infrastructure/output/persistence/entity/InventoryEntity.java` | create | R2DBC entity con campo `version` |
| `infrastructure/output/persistence/repository/OrderR2dbcRepository.java` | create | `ReactiveCrudRepository` |
| `infrastructure/output/persistence/repository/WarehouseR2dbcRepository.java` | create | Custom queries con `@Query` |
| `infrastructure/output/persistence/repository/InventoryR2dbcRepository.java` | create | Custom UPDATE con version check |
| `infrastructure/output/geocoding/MockGeocodingAdapter.java` | create | Implementa `GeocodingPort`; devuelve coords deterministas por ciudad |
| `infrastructure/output/payment/MockPaymentAdapter.java` | create | Implementa `PaymentPort`; simula éxito/fallo configurable |
| `infrastructure/config/ApplicationConfig.java` | create | `@Configuration` — wiring de puertos y adaptadores |
| `docker-compose.yml` | create | PostgreSQL local para dev |

---

## Interfaces / Contracts

### POST /orders

**Request:**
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

**Headers:** `X-Idempotency-Key: <uuid>` (opcional)

**Response 201:**
```json
{
  "orderId": "uuid",
  "status": "CONFIRMED",
  "warehouseId": "uuid",
  "totalAmount": { "amount": 99.99, "currency": "USD" },
  "paymentTransactionId": "txn_abc123",
  "createdAt": "2026-03-22T10:00:00Z"
}
```

**Error responses:**
| Code | Reason |
|------|--------|
| 400  | Request inválida (validación) |
| 402  | Pago rechazado |
| 409  | Race condition en stock (reintentar) |
| 422  | Ningún warehouse tiene todos los productos |

### Key SQL — findEligible warehouses

```sql
SELECT w.id, w.name, w.latitude, w.longitude
FROM warehouses w
WHERE (
    SELECT COUNT(DISTINCT i.product_id)
    FROM inventory i
    WHERE i.warehouse_id = w.id
      AND (i.product_id, i.quantity) IN (
          -- subquery dinámica: cada (productId, minQty) del request
          VALUES (:p1, :q1), (:p2, :q2) ...
      )
      AND i.quantity >= <required_qty_for_that_product>
) = :totalDistinctProducts
```
> Implementado como query dinámica en `WarehouseRepositoryAdapter` usando `DatabaseClient`.

### Optimistic lock — reserveStock

```sql
UPDATE inventory
SET quantity = quantity - :qty, version = version + 1
WHERE warehouse_id = :warehouseId
  AND product_id   = :productId
  AND quantity     >= :qty
  AND version      = :currentVersion
```
Si `rowsUpdated == 0` → retry. Máx 3 intentos con backoff exponencial (`Mono.retryWhen`).

---

## Testing Strategy

| Layer | What to Test | Approach |
|-------|-------------|----------|
| `WarehouseSelectionService` | Haversine correcto, selección del más cercano, empate | JUnit 5, test puro (no Spring) |
| `CreateOrderService` | Flujo completo, compensación en pago fallido, idempotencia | JUnit 5 + Mockito + StepVerifier |
| `WarehouseRepositoryAdapter` | findEligible query, reserveStock optimistic lock | `@DataR2dbcTest` + Testcontainers PostgreSQL |
| `OrderController` | 201/400/402/409/422, header idempotency | `WebTestClient` + mock use case |
| Integration | Full flow happy path + payment failure compensation | `@SpringBootTest` + Testcontainers |

> Per assignment: tests no son obligatorios, pero la estructura facilita añadirlos sin refactor.
