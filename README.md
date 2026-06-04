# 🍽️ Restaurant Ordering System

An event-driven microservices system built with **Kotlin**, **Spring Boot**, **RabbitMQ**, and **PostgreSQL**.

## Architecture

### Level 1 — System Context

```mermaid
C4Context
    title System Context — Restaurant Ordering System

    Person(guest, "Guest", "Sits at a table and places food orders from their browser")
    Person(cook, "Cook", "Monitors the kitchen display and marks dishes as ready")
    Person(waiter, "Waiter", "Monitors the waiter display and delivers dishes to tables")

    System(ros, "Restaurant Ordering System", "Handles order placement, kitchen coordination and dish delivery across one or more restaurants")

    Rel(guest, ros, "Places and tracks orders", "Browser / HTTP")
    Rel(cook, ros, "Views and updates kitchen tickets", "Browser / HTTP")
    Rel(waiter, ros, "Views pending deliveries and confirms serving", "Browser / HTTP")
```

### Level 2 — Containers

```mermaid
C4Container
    title Container Diagram — Restaurant Ordering System

    Person(guest, "Guest")
    Person(cook, "Cook")
    Person(waiter, "Waiter")

    System_Boundary(ros, "Restaurant Ordering System") {

        Container(menu_svc, "menu-service", "Spring Boot :8081", "Serves the menu catalogue per restaurant")
        Container(ordering_svc, "ordering-service", "Spring Boot :8082", "Order placement, status tracking and outbox relay")
        Container(kitchen_svc, "kitchen-service", "Spring Boot :8083", "Kitchen ticket lifecycle — cook marks dishes ready")
        Container(waiter_svc, "waiter-service", "Spring Boot :8084", "Delivery tracking — waiter marks dishes served")

        ContainerDb(menu_db, "menu_db", "PostgreSQL", "Menu items per restaurant")
        ContainerDb(ordering_db, "ordering_db", "PostgreSQL", "Orders, order items, tables and outbox events")
        ContainerDb(kitchen_db, "kitchen_db", "PostgreSQL", "Kitchen tickets and ticket items")
        ContainerDb(waiter_db, "waiter_db", "PostgreSQL", "Pending and completed deliveries")

        Container(broker, "Message Broker", "RabbitMQ", "Topic exchange with DLQs — routes async events between services")
    }

    Rel(guest, ordering_svc, "POST /restaurant/{id}/table/{n}/order", "REST / HTTP")
    Rel(guest, menu_svc, "GET /restaurant/{id}/menu", "REST / HTTP")
    Rel(cook, kitchen_svc, "GET /restaurant/{id}/ticket  PUT .../ready", "REST / HTTP")
    Rel(waiter, waiter_svc, "GET /restaurant/{id}/delivery/pending  PUT .../serve", "REST / HTTP")

    Rel(ordering_svc, menu_svc, "Fetches item name by ID", "REST / HTTP")
    Rel(ordering_svc, ordering_db, "Reads / Writes", "JPA / JDBC")
    Rel(menu_svc, menu_db, "Reads / Writes", "JPA / JDBC")
    Rel(kitchen_svc, kitchen_db, "Reads / Writes", "JPA / JDBC")
    Rel(waiter_svc, waiter_db, "Reads / Writes", "JPA / JDBC")

    Rel(ordering_svc, broker, "Publishes OrderPlacedEvent", "AMQP — order.placed")
    Rel(broker, kitchen_svc, "Delivers OrderPlacedEvent", "AMQP — order.placed.queue")
    Rel(kitchen_svc, broker, "Publishes DishReadyEvent", "AMQP — dish.ready")
    Rel(broker, waiter_svc, "Delivers DishReadyEvent", "AMQP — dish.ready.queue")
    Rel(waiter_svc, broker, "Publishes DishServedEvent", "AMQP — dish.served")
    Rel(broker, ordering_svc, "Delivers DishServedEvent", "AMQP — dish.served.queue")
```

## Project Structure

```
restaurant-ordering-system/
├── common-lib/          Shared events, DTOs, exceptions and RabbitMQ topology
├── menu-service/        Menu catalogue API                :8081
├── ordering-service/    Guest order placement & tracking  :8082
├── kitchen-service/     Kitchen ticket workflow           :8083
├── waiter-service/      Delivery workflow                 :8084
├── postgres/init.sql    Creates one DB per service
├── docker-compose.yml
└── CURL_COMMANDS.md     Endpoint examples
```

## Decisions

| Choice                                                       | Reason                                                                                                                                                                                                                              |
|--------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **`restaurantId` on all APIs, entities and events**          | Enables multiple restaurants from day one without changing domain model later. Adding it after the fact would require risky data migrations and API breaking changes.                                                               |
| **RabbitMQ topic exchange with shared queues**               | A single exchange with routing keys keeps topology simple and observable. Consumers are decoupled from producers — adding a new consumer requires only a new binding, not a producer change.                                        |
| **One PostgreSQL database per service**                      | Each service owns its schema with no shared tables. This enforces domain boundaries, allows independent migrations, and prevents one service from reading or corrupting another service's data.                                     |
| **Outbox Pattern in ordering-service**                       | Eliminates the dual-write problem between the database and the message broker. The order record and the event intent are committed atomically; publishing is a separate concern handled by a scheduler.                             |
| **DLQ on every queue**                                       | No message is ever silently lost. Any failure after retry exhaustion lands in a DLQ where it can be inspected, replayed, or parked for alerting.                                                                                    |
| **Spring Retry with exponential backoff**                    | Transient failures (brief DB or network blip) are retried automatically without operator intervention, reducing DLQ noise for recoverable errors.                                                                                   |
| **Idempotency on all consumers**                             | Because RabbitMQ guarantees at-least-once delivery, consumers must be safe to re-run. Checking for an existing record by a business key before inserting ensures no duplicates regardless of retry or replay.                       |
| **Event includes `menuItemName` alongside `menuItemId`**     | Event-carried state transfer: downstream services (kitchen, waiter) can display the dish name without calling menu-service at consume time. It also preserves the name as it was at order time, even if the menu changes later.     |
| **`@Async` publishing in kitchen and waiter**                | The HTTP response to the cook or waiter is returned immediately without waiting for the broker call, keeping the UI responsive. Publishing is best-effort; in production these services would also benefit from the outbox pattern. |
| **Virtual threads (`spring.threads.virtual.enabled: true`)** | Allows the JVM to handle many concurrent I/O-bound requests cheaply without the overhead of platform thread pools, improving throughput without reactive complexity.                                                                |
| **RabbitMQ and PostgreSQL not region-sharded from day one**  | Premature partitioning would add broker cluster management, cross-region routing logic, and DB shard keys before any evidence that they are needed. The current design is a clean foundation to evolve from.                        |

### Why not massive-scale infrastructure from day one?

The expansion pattern is unknown: it could be 100 restaurants in one city, 100 across one country, or 1000 worldwide.
Each scenario implies different partitioning strategies. Building region-aware brokers and sharded databases
before traffic exists would mean:

- significantly higher infrastructure and operational cost
- more failure surfaces and harder debugging for a product that is still evolving
- risk of choosing the wrong partitioning model and having to redo it anyway

The current design is deliberately sized for early growth while keeping a clear upgrade path.

### How this could scale to thousands of restaurants

1. `restaurantId` is already a first-class key in APIs, DB, and events — no domain model changes needed.
2. Add regional routing keys to RabbitMQ (e.g. `order.placed.eu.west`) and deploy regional consumer groups.
3. Deploy service replicas per region behind a regional load balancer.
4. Partition databases by region or tenant bucket when query volume justifies it.
5. Keep cross-region analytics in a separate read model, decoupled from transactional workloads.

## Fault Tolerance

| Mechanism               | Where            | Why                                                                          |
|-------------------------|------------------|------------------------------------------------------------------------------|
| **Outbox Pattern**      | ordering-service | Order + event saved in 1 DB transaction, avoiding dual-write inconsistencies |
| **Durable queues**      | RabbitMQ         | Messages survive broker restarts                                             |
| **Dead Letter Queues**  | All queues       | Failed messages are retained for analysis and replay                         |
| **Spring Retry (3×)**   | All consumers    | Transient failures retried before DLQ                                        |
| **Idempotency checks**  | kitchen + waiter | Safe repeated message delivery                                               |
| **Pessimistic locking** | Outbox relay     | Multiple ordering replicas do not double-publish                             |

#### Outbox Pattern
When an order is placed, the order record and the outbox event are saved together in a single PostgreSQL transaction. 
A separate scheduler polls the outbox table every 2 seconds, publishes pending events to RabbitMQ, and marks them as sent. 
This means the domain change and the intent to publish are never separated — if the service crashes before publishing, 
the event is still in the outbox and will be picked up on the next poll. 
This is currently only implemented in `ordering-service`; `kitchen-service` and `waiter-service` publish directly to RabbitMQ
and would benefit from the same pattern.

#### Durable Queues
All queues and exchanges are declared as durable, meaning RabbitMQ persists their definitions and messages to disk. 
If the broker restarts, messages that were not yet consumed are not lost.

#### Dead Letter Queues (DLQs)
Each live queue (`order.placed.queue`, `dish.ready.queue`, `dish.served.queue`) is configured with a dead-letter exchange (`restaurant.dlx`). 
When a consumer rejects a message after exhausting all retries (nack without requeue), 
RabbitMQ automatically routes it to the corresponding DLQ (`order.placed.dlq`, etc.). No message is silently dropped. 
DLQs currently require manual inspection via the RabbitMQ Management UI or API — in a production system, alerting on DLQ depth
and automated replay tooling would be added.

#### Spring Retry
Each `@RabbitListener` method is annotated with `@Retryable(maxAttempts = 3)` with exponential backoff (1s → 2s → 4s). 
This means transient failures such as a brief database hiccup or network blip are retried automatically 
before the message is considered failed and sent to the DLQ.

#### Idempotency Checks
Before creating a kitchen ticket or a delivery record, each consumer checks whether a record for that event already exists 
(by `orderId` or `orderItemId`). This means safely re-delivering a message — for example after a retry or a broker restart — will not 
create duplicate records.

#### Pessimistic Locking on Outbox Relay
The outbox relay query uses `@Lock(LockModeType.PESSIMISTIC_WRITE)` so that if multiple replicas of `ordering-service` 
are running simultaneously, only one instance processes a given batch of outbox events. This prevents duplicate publishes 
without needing external coordination.

## Event Payload Contracts

### `OrderPlacedEvent` — ordering-service → kitchen-service

| Field                  | Type          | Description                             |
|------------------------|---------------|-----------------------------------------|
| `orderId`              | Long          | Unique order identifier                 |
| `restaurantId`         | Long          | Restaurant the order belongs to         |
| `tableNumber`          | Int           | Table that placed the order             |
| `items[].orderItemId`  | Long          | Idempotency key for each item           |
| `items[].menuItemId`   | Long          | Reference to the menu item              |
| `items[].menuItemName` | String        | Snapshot of the dish name at order time |
| `items[].quantity`     | Int           | Number of portions ordered              |
| `placedAt`             | LocalDateTime | When the order was placed               |

### `DishReadyEvent` — kitchen-service → waiter-service

| Field          | Type          | Description                                                  |
|----------------|---------------|--------------------------------------------------------------|
| `orderId`      | Long          | Order the dish belongs to                                    |
| `restaurantId` | Long          | Restaurant context                                           |
| `tableNumber`  | Int           | Table to deliver to                                          |
| `orderItemId`  | Long          | Idempotency key — matches `OrderItem.id` in ordering-service |
| `menuItemName` | String        | Dish name to show the waiter                                 |
| `readyAt`      | LocalDateTime | When the cook marked it ready                                |

### `DishServedEvent` — waiter-service → ordering-service

| Field          | Type          | Description                        |
|----------------|---------------|------------------------------------|
| `restaurantId` | Long          | Restaurant context                 |
| `orderId`      | Long          | Order to update                    |
| `tableNumber`  | Int           | Table that received the dish       |
| `orderItemId`  | Long          | Item to mark as SERVED             |
| `servedAt`     | LocalDateTime | When the waiter delivered the dish |

## How to Run

```bash
docker compose up --build
```

| Service          | URL                        | Purpose              |
|------------------|----------------------------|----------------------|
| menu-service     | http://localhost:8081      | Menu API             |
| ordering-service | http://localhost:8082      | Guest terminal UI    |
| kitchen-service  | http://localhost:8083      | Kitchen display UI   |
| waiter-service   | http://localhost:8084      | Waiter display UI    |
| RabbitMQ UI      | http://localhost:15672     | guest / guest        |

There are also [curl examples](CURL_COMMANDS.md) for every endpoint.

```bash
# Stop and remove containers
docker compose down

# Stop and also wipe all data volumes (full reset)
docker compose down -v
```

## Missing for Production Readiness

- **Tests** — unit tests for service logic, integration tests with Testcontainers (PostgreSQL + RabbitMQ), contract tests for event schemas
- **Structured logging** — JSON log format with a correlation/trace ID on every log line so requests can be followed across services
- **Distributed tracing** — OpenTelemetry instrumentation to trace a request from guest order through kitchen to waiter delivery
- **Metrics and alerting** — queue lag, DLQ depth, outbox backlog size, retry rates, p99 latency — with alerts before things fail silently
- **Outbox pattern for kitchen and waiter** — direct RabbitMQ publishing in those services has a dual-write gap; the outbox pattern already used in ordering-service should be extended
- **Security** — Spring Security with authentication and role-based access (guest, cook, waiter, admin); secrets moved out of `application.yml` and into a secrets manager or Kubernetes secrets
- **API versioning** — event schema changes and REST contract changes need a versioning strategy to avoid breaking consumers
- **Graceful shutdown** — ensure in-flight messages and outbox relay are flushed cleanly before the process exits
- **Rate limiting and input validation** — protect endpoints from abuse and enforce stricter payload validation with `@Valid`
- **Health and readiness probes** — `/actuator/health/liveness` and `/actuator/health/readiness` split so Kubernetes can distinguish a starting container from a broken one
- **Load and performance testing** — baseline throughput numbers, identify bottlenecks before go-live
- **Database migrations** — replace `ddl-auto: update` with Flyway or Liquibase for controlled, versioned, rollback-safe schema changes
