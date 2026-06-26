# Flash Sale Modular Monolith Architecture

This document details the architecture, design patterns, event flows, database schemas, and concurrency controls of the Flash Sale modular monolith application.

---

## 1. Module Responsibilities

The application is designed as a modular monolith. Each module is encapsulated with clear boundaries, communicating via internal method invocations or asynchronously through Kafka events:

```mermaid
graph TD
    App[flash-sale-app] --> Inventory[flash-sale-inventory]
    App --> Order[flash-sale-order]
    App --> Payment[flash-sale-payment]
    Order --> Shared[flash-sale-shared]
    Inventory --> Shared
    Payment --> Shared
```

*   **`flash-sale-app`**: The bootstrapping module. Contains the Spring Boot main application class (`FlashSaleApplication`), configuration files (`application.yml`), enables scheduling, and aggregates OpenAPI/Swagger endpoints.
*   **`flash-sale-shared`**: Contains common utilities, global configurations (Redis connection, Kafka serialization templates), base models, and shared exception definitions (`GlobalExceptionHandler`, `BadRequestException`, `ResourceNotFoundException`, etc.).
*   **`flash-sale-inventory`**: Manages catalog products (`Product`) and specific campaigns (`FlashSaleProduct`). Performs time-window checks and atomic stock reserves/releases.
*   **`flash-sale-order`**: Handles checkout orchestration. Validates checkout rules, verifies request idempotency, reserves stock, stores pending orders in PostgreSQL, and schedules pending order expirations.
*   **`flash-sale-payment`**: Simulates the transaction checkout process with payment gateways. Runs random mock simulations (80% success rate), processes forced outcome calls, and dispatches success/failed event messages.

---

## 2. Database Schema

All modules read from/write to a shared PostgreSQL database instance, mapping to distinct schemas or tables:

### `products` Table (Catalog Products)
Managed by the `flash-sale-app` catalog catalog endpoints:
*   `id` (BIGINT, PK, Auto-Increment)
*   `sku` (VARCHAR, Unique, Not Null)
*   `name` (VARCHAR, Not Null)
*   `description` (TEXT)
*   `price` (NUMERIC(10,2), Not Null)
*   `stock` (INTEGER, Not Null)
*   `created_at` (TIMESTAMP, Auto-created)
*   `updated_at` (TIMESTAMP, Auto-updated)

### `flash_sale_products` Table (Campaign Inventory)
Managed by `flash-sale-inventory`:
*   `id` (BIGINT, PK, Auto-Increment)
*   `product_id` (BIGINT, FK -> products.id, Not Null)
*   `name` (VARCHAR, Not Null)
*   `price` (NUMERIC(10,2), Not Null)
*   `stock` (INTEGER, Not Null)
*   `start_time` (TIMESTAMP, Not Null)
*   `end_time` (TIMESTAMP, Not Null)
*   `created_at` (TIMESTAMP)
*   `updated_at` (TIMESTAMP)

### `orders` Table (Checkout Records)
Managed by `flash-sale-order`:
*   `id` (BIGINT, PK, Auto-Increment)
*   `product_id` (BIGINT, FK -> flash_sale_products.id, Not Null)
*   `user_id` (BIGINT, Not Null)
*   `idempotency_key` (VARCHAR, Unique, Nullable)
*   `quantity` (INTEGER, Not Null)
*   `total_price` (NUMERIC(10,2), Not Null)
*   `status` (VARCHAR - PENDING, PAID, CANCELLED, FAILED)
*   `created_at` (TIMESTAMP)
*   `updated_at` (TIMESTAMP)

### `payments` Table (Simulated Gateway Ledger)
Managed by `flash-sale-payment`:
*   `id` (BIGINT, PK, Auto-Increment)
*   `order_id` (BIGINT, Unique, Not Null)
*   `user_id` (BIGINT, Not Null)
*   `amount` (NUMERIC(10,2), Not Null)
*   `status` (VARCHAR - PENDING, COMPLETED, FAILED, REFUNDED)
*   `transaction_id` (VARCHAR, Unique, Nullable)
*   `created_at` (TIMESTAMP)
*   `updated_at` (TIMESTAMP)

---

## 3. Redis Key Design

Redis is used as the hot, ultra-fast tier to manage stock count allocation in memory and handle high concurrency checkouts without overloading PostgreSQL:

| Key Format | Type | Description |
| :--- | :--- | :--- |
| `flash-sale:product:{productId}:stock` | `String` | Tracks the remaining stock of a campaign product. Initialized from PostgreSQL on first reserve check. |

---

## 4. Kafka Topics & Event Flow

Async message broker messaging decouples transactional order placing from asynchronous credit card authorization simulation:

```
[Customer Request] -> POST /api/orders
                          │
                  (Reserve Stock)
                          │
                  Create PENDING order
                          │
              Publish: payment.requested
                          │
            ┌─────────────┴─────────────┐
            ▼                           ▼
  [Payment Requested Consumer]   [Client HTTP Response]
            │
 (Run 80% Sim / Force API)
            │
            ├───────────────────────────┐
            ▼ (If Success)              ▼ (If Fail)
    Publish: payment.success     Publish: payment.failed
            │                           │
            ▼                           ▼
    Mark Order as PAID          Mark Order as CANCELLED &
                                Release Stock in Redis/DB
```

### Registered Topics
1.  **`payment.requested`**: Dispatched by `flash-sale-order` after reserving stock. Contains order amount and details.
2.  **`payment.success`**: Dispatched by `flash-sale-payment` when credit checkout succeeds.
3.  **`payment.failed`**: Dispatched by `flash-sale-payment` when simulated card authorization fails.

---

## 5. Order State Transitions

Orders flow through the following states:

```mermaid
stateDiagram-v2
    [*] --> PENDING : Order created, Stock reserved in Redis
    PENDING --> PAID : payment.success event received
    PENDING --> CANCELLED : payment.failed event / 5-min timeout (Scheduler)
    PAID --> [*]
    CANCELLED --> [*]
```

*   **`PENDING`**: Initial state. Stock reserved in Redis and DB, awaiting card processing.
*   **`PAID`**: Payment completed successfully. Order closed.
*   **`CANCELLED`**: Cancelled due to payment rejection or timeout. Triggers stock release back to Redis and DB.

---

## 6. Payment State Transitions

Payments represent transactions recorded inside the checkout ledger:

```mermaid
stateDiagram-v2
    [*] --> PENDING : Payment event received from consumer
    PENDING --> COMPLETED : Sim/Forced success outcome (80% rate)
    PENDING --> FAILED : Sim/Forced failure outcome (20% rate)
    COMPLETED --> REFUNDED : Return processing (Administrative override)
```

---

## 7. Idempotency Approach

To ensure API safety during network retries (e.g. users tapping the "Buy Now" button multiple times):
1.  **Request Header**: Clients supply a unique `Idempotency-Key` string in the request header.
2.  **Pre-check**: `OrderServiceImpl` queries PostgreSQL `orders` table by `idempotency_key`. If an order exists with that key, the saved response is instantly returned.
3.  **Database Constraint**: A unique database index on the `idempotency_key` column serves as the ultimate constraint, rejecting duplicate transaction insertions at the database level.

---

## 8. Concurrency Approach

Flash sales generate massive traffic spikes. To guarantee overselling protection:
1.  **Atomic Redis Operations**: Stock decrements run on Redis using the `DECR` operator (`decrement(...)`), which is single-threaded and atomic.
2.  **Rollback Mechanism**: If the atomic decrement yields a negative count, it is rolled back (`increment(...)`) and an `OutOfStockException` is thrown.
3.  **Consistency**: In-memory Redis changes are saved to Postgres within the Spring `@Transactional` context of `InventoryService`.
