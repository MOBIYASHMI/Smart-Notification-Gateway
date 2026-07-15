# Smart Notification Gateway

A distributed, event-driven notification platform built with Spring Boot microservices. It schedules notifications, hands them off to Kafka for asynchronous delivery, and tracks the outcome of every delivery attempt — including retries and permanent failures — independently of the scheduling path.

The project is deliberately built the way a production notification pipeline (think Swiggy, Amazon, Razorpay) is structured: a stateless gateway in front, a scheduler that owns "what to send and when," Kafka decoupling that from "how to actually send it," and a sender that owns delivery outcomes in its own database.

---

## Architecture Diagram

```mermaid
flowchart TD
    Client([Client / Postman])

    subgraph Edge
        Gateway["Spring Cloud Gateway<br/>:9000"]
    end

    subgraph Services
        Scheduler["Notification Scheduler Service<br/>:8080"]
        Sender["Notification Sender Service<br/>:8081<br/>(Kafka consumer, no REST API)"]
    end

    subgraph Messaging
        Kafka[("Kafka topic:<br/>notifications.send")]
        DLT[("Kafka topic:<br/>notifications.send.DLT")]
    end

    subgraph Data
        SchedulerDB[(scheduler_db)]
        SenderDB[(sender_db)]
    end

    Discovery["Eureka Discovery Server<br/>:8761"]

    Client -->|HTTP| Gateway
    Gateway -->|lb://notification-scheduler| Scheduler
    Scheduler -->|persists| SchedulerDB
    Scheduler -->|"@Scheduled every 10s<br/>publishes due notifications"| Kafka
    Kafka -->|@KafkaListener| Sender
    Sender -->|persists delivery outcome| SenderDB
    Sender -.->|exhausted retries| DLT

    Discovery -.->|registers/discovers| Gateway
    Discovery -.->|registers/discovers| Scheduler
    Discovery -.->|registers/discovers| Sender
```

---

## Tech Stack

- **Java 21**, **Spring Boot 3.5**
- **Spring Cloud Gateway** — API routing and load balancing
- **Netflix Eureka** (Spring Cloud) — service discovery
- **Apache Kafka** (+ Zookeeper, Kafka UI) — asynchronous messaging
- **Spring Data JPA** + **MySQL** (Docker) / **H2** (local dev)
- **Spring Validation**, **SLF4J**, **Spring Boot Actuator**
- **Docker** & **Docker Compose**

---

## Microservices

### 1. notification-discovery (`:8761`)
Eureka Server. Every other service registers itself here on startup; the gateway uses it to resolve `lb://` routes instead of hardcoded hostnames. Dashboard at [http://localhost:8761](http://localhost:8761).

### 2. notification-gateway (`:9000`)
Single entry point for clients. Routes `/api/**` to the scheduler service via Eureka-resolved load balancing (`lb://notification-scheduler`) — no hardcoded URIs. The sender service is intentionally **not** routed through the gateway: it's a Kafka consumer with no public REST surface.

### 3. notification-scheduler-service (`:8080`)
Owns notification scheduling:
- Accepts `POST /api/notify` and `POST /api/bulk` requests, validates them, and persists them as `PENDING`.
- Exposes `GET /api/pending` and `GET /api/due` for visibility into the queue.
- Every 10 seconds, a `@Scheduled` job picks up due (`PENDING`, `scheduledAt <= now`) notifications, publishes each as a `NotificationMessage` to the `notifications.send` Kafka topic, and flips its status to `PUBLISHED`.
- Owns its own database (`scheduler_db`) — it does **not** know whether a notification was ultimately delivered.

### 4. notification-sender-service (`:8081`)
Owns delivery:
- Consumes `NotificationMessage` events from `notifications.send`.
- Simulates handing the message to a provider (email/SMS/push) — the failure rate is configurable (`notification.sender.simulated-failure-rate`, default 20%) so the retry pipeline is actually observable in the logs.
- On failure, the exception propagates to Kafka's container-managed error handler, which retries with **exponential backoff** (4 attempts: 2s → 4s → 8s → 16s) without blocking on `Thread.sleep` inside the listener.
- After retries are exhausted, the message is published to `notifications.send.DLT` and the matching delivery log is marked `FAILED`.
- Owns its own database (`sender_db`), tracking `attempts`, `status` (`RETRYING` / `SENT` / `FAILED`), and `errorMessage` per notification.
- Has **no REST API by design** — it's a pure event-driven worker, not a request-driven service.

---

## Project Structure

```
Smart-Notification-Gateway/
└── my-notification-system/
    ├── docker-compose.yml
    ├── notification-discovery/       # Eureka server
    ├── notification-gateway/         # Spring Cloud Gateway
    ├── notification-scheduler-service/
    │   └── src/main/java/com/notification/service/
    │       ├── controller/           # REST endpoints
    │       ├── service/               # scheduling + Kafka publish logic
    │       ├── repository/            # Spring Data JPA
    │       ├── model/                 # Notification entity, Status enum
    │       ├── dto/                   # request/response/Kafka DTOs
    │       └── exception/             # @RestControllerAdvice
    └── notification-sender-service/
        └── src/main/java/com/notification/sender/
            ├── kafka/                 # @KafkaListener + retry/DLT config
            ├── service/                # delivery simulation
            ├── repository/             # Spring Data JPA
            ├── model/                  # DeliveryLog entity, DeliveryStatus enum
            ├── dto/                    # Kafka payload DTO
            └── exception/               # NotificationDeliveryException
```

---

## Communication Flow

1. Client sends `POST /api/notify` to the **gateway** (`:9000`).
2. Gateway resolves `notification-scheduler` via Eureka and forwards the request.
3. **Scheduler** validates the payload, saves it as `PENDING` in `scheduler_db`.
4. Every 10 seconds, the scheduler's background job queries for due `PENDING` notifications, publishes each to Kafka topic `notifications.send`, and marks it `PUBLISHED`.
5. **Sender** consumes the message, simulates delivery, and records the outcome (`SENT`/`RETRYING`/`FAILED`) in `sender_db`.
6. If delivery keeps failing, the message ends up on `notifications.send.DLT` after 4 retries, and the delivery log is marked `FAILED`.

---

## Kafka Flow

| Stage | Detail |
|---|---|
| **Producer** | Scheduler service, `KafkaTemplate<String, NotificationMessage>`, keyed by notification ID |
| **Topic** | `notifications.send` |
| **Serialization** | `JsonSerializer` (producer) / `JsonDeserializer` (consumer), trusted package `com.notification.sender.dto` |
| **Consumer group** | `notification-sender-group` |
| **Retry** | Container-managed `DefaultErrorHandler` with `ExponentialBackOffWithMaxRetries` (4 retries, 2s→16s) — no blocking `Thread.sleep` in the listener |
| **Dead-letter topic** | `notifications.send.DLT`, published via `DeadLetterPublishingRecoverer` after retries are exhausted |
| **Delivery log** | Every attempt updates a `DeliveryLog` row (`attempts`, `status`, `sentAt`, `errorMessage`) in `sender_db` |

---

## API Documentation

All endpoints are served by the scheduler service and reachable either directly (`:8080`) or through the gateway (`:9000`).

### `POST /api/notify`
Schedule a single notification.

**Request**
```json
{
  "recipient": "user@example.com",
  "channel": "EMAIL",
  "message": "Your order has shipped!",
  "scheduledAt": "2026-07-15T10:30:00Z"
}
```

**Response** `200 OK`
```json
{
  "message": "Notification scheduled successfully",
  "data": {
    "id": 1,
    "recipient": "user@example.com",
    "channel": "EMAIL",
    "message": "Your order has shipped!",
    "scheduledAt": "2026-07-15T10:30:00Z",
    "createdAt": "2026-07-15T10:00:00Z",
    "status": "PENDING"
  }
}
```

### `POST /api/bulk`
Schedule multiple notifications in one call. Body is a JSON array of the same shape as `/api/notify`.

**Response** `200 OK`
```json
{
  "message": "2 notifications scheduled successfully",
  "data": [
    { "id": 1, "recipient": "a@example.com", "channel": "EMAIL", "message": "Hi", "scheduledAt": "2026-07-15T10:30:00Z", "createdAt": "2026-07-15T10:00:00Z", "status": "PENDING" },
    { "id": 2, "recipient": "b@example.com", "channel": "SMS", "message": "Hi", "scheduledAt": "2026-07-15T10:31:00Z", "createdAt": "2026-07-15T10:00:00Z", "status": "PENDING" }
  ]
}
```

### `GET /api/due`
Notifications that are `PENDING` and whose `scheduledAt` has passed.

**Response** `200 OK`
```json
{
  "count": 1,
  "notifications": [
    { "id": 1, "recipient": "user@example.com", "channel": "EMAIL", "message": "Your order has shipped!", "scheduledAt": "2026-07-15T10:30:00Z", "createdAt": "2026-07-15T10:00:00Z", "status": "PENDING" }
  ]
}
```

### `GET /api/pending`
All `PENDING` notifications, regardless of scheduled time.

**Response** `200 OK` — same shape as `/api/due`.

### Validation errors
Any request that fails `@Valid` validation returns `400 Bad Request`:
```json
{
  "timestamp": "2026-07-15T10:00:00Z",
  "status": 400,
  "error": "Validation failed",
  "details": ["recipient: recipient is required"]
}
```

---

## Docker

All commands below run from `my-notification-system/`.

**Build and start everything:**
```bash
docker compose up --build
```

**Start in the background:**
```bash
docker compose up --build -d
```

**Stop everything:**
```bash
docker compose down
```

**Stop and wipe the MySQL volumes (fresh state):**
```bash
docker compose down -v
```

Startup order is enforced via healthchecks: Zookeeper → Kafka → (Eureka, MySQL instances) → scheduler/sender services → gateway. Each Spring Boot service exposes `/actuator/health`, which Docker Compose polls before marking a dependent service as startable.

---

## Running Without Docker (IntelliJ)

Each module runs standalone against an in-memory H2 database — no MySQL or Docker required for local development.

1. Start Kafka + Zookeeper locally (either via `docker compose up zookeeper kafka kafka-ui` or a local install), listening on `localhost:9092`.
2. Run `notification-discovery` first (Eureka must be up before the other services register).
3. Run `notification-scheduler-service` and `notification-sender-service`.
4. Run `notification-gateway` last.
5. Each service's `application.properties` defaults to `localhost` for both Kafka and Eureka, so no environment variables are needed for local runs.

---

## Prerequisites

- Java 21
- Maven (or use the bundled `./mvnw` wrapper in each module)
- Docker & Docker Compose (for the full containerized stack)

---

## How to Run

```bash
# 1. Clone the repository
git clone <repo-url>
cd Smart-Notification-Gateway/my-notification-system

# 2. Build and start the full stack
docker compose up --build

# 3. Schedule a notification (scheduledAt in the past = picked up on the next 10s cycle)
curl -X POST http://localhost:9000/api/notify \
  -H "Content-Type: application/json" \
  -d '{"recipient":"user@example.com","channel":"EMAIL","message":"Hello!","scheduledAt":"2026-01-01T00:00:00Z"}'

# 4. Watch it move through the pipeline
curl http://localhost:9000/api/pending
docker compose logs -f sender-service
```

---

## Dashboards

| Tool | URL |
|---|---|
| Eureka Dashboard | http://localhost:8761 |
| Kafka UI | http://localhost:8085 |
| Gateway | http://localhost:9000 |
| Scheduler direct | http://localhost:8080 |

---

## Future Improvements

- JWT authentication at the gateway
- Rate limiting per client
- Circuit breaker (Resilience4j) between gateway and downstream services
- Distributed tracing (Micrometer Tracing + Zipkin/Tempo)
- Prometheus metrics + Grafana dashboards
- Redis for idempotency/dedup on the consumer side
- Real email provider integration (SES/SendGrid)
- Real SMS provider integration (Twilio)
- Push notification support (FCM/APNs)
- Cloud deployment (Kubernetes manifests / Helm chart)
