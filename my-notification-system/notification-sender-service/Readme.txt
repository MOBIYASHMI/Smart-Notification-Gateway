Why is there NO Controller in Notification Sender Microservice?
Because this microservice is event-driven, not request-driven.

🔵 Notification Scheduler Service

✔ Has REST endpoints
✔ Receives /notify calls
✔ Stores notifications
✔ Uses scheduler to pick due messages
✔ Publishes them to Kafka

🔵 Notification Sender Service

❌ No REST API
❌ No controllers
✔ PASSIVELY listens to Kafka topic
✔ Processes notification events asynchronously
✔ Sends email/SMS
✔ Works independently

🧠 Why NO controller?
Because external clients (UI, mobile app) NEVER call the sender service directly.
They only call:
User → Scheduler Service → Kafka → Sender Service

Sender service is driven by Kafka events, not HTTP requests.
This is a standard design in microservices:

| Microservice | Type              | Trigger        |
| ------------ | ----------------- | -------------- |
| Scheduler    | REST + Cron       | HTTP           |
| Sender       | Worker / Consumer | Kafka messages |

This design makes the system scalable, reliable, and decoupled.

This line makes it consume messages automatically:
@KafkaListener(topics = "notifications.send", groupId = "notification-sender-group")

Meaning:
* When Scheduler publishes to Kafka → kafkaTemplate.send("notifications.send", message)
* Kafka stores the message
* Kafka pushes it to any consumer inside "notification-sender-group"

So the Sender microservice immediately receives the message.


Should both microservices use the same database? — NO!

In microservices architecture, every service must have its own database.
This is a crucial rule:
Database-per-service pattern

Reason 1 — Loose coupling
If both services shared the same DB:
* Schema changes in one service → break the other
* Hard to deploy independently
* Hard to scale independently

💡 Reason 2 — Service autonomy
Each microservice must own its own data.
example:
Scheduler Service DB:
| notification_id | recipient                 | message | scheduled_at | status    |
| --------------- | ------------------------- | ------- | ------------ | --------- |
| 1               | [a@x.com](mailto:a@x.com) | Hi      | 2025-11-01   | PUBLISHED |

Scheduler owns:
Scheduling logic
Status: PENDING, PUBLISHED

Sender Service DB:
| send_id | notification_id | status | sent_at    | attempts |
| ------- | --------------- | ------ | ---------- | -------- |
| 1       | 1               | SENT   | 2025-11-01 | 1        |

Sender owns:
Sending attempts
Failure logs
Retry history

Reason 3 — Technology independence
Tomorrow:
Scheduler DB → PostgreSQL
Sender DB → MongoDB
This is only possible when databases are separate.

Sender receives JSON, not DB row.
This is how microservices communicate:
✔ NOT through shared DB
✔ ONLY through events/messages

Microservices must communicate through:
* Kafka / RabbitMQ (async)
* REST APIs (sync)
* gRPC (sync)
* Webhooks (event-driven)

✔ Sender Service has NO endpoints because:
It is a background worker, not a public REST API.

This is a classic pattern:
✔ Order Service publishes → “order.created”
✔ Inventory Service consumes → reduces stock
✔ Email Service consumes → sends confirmation mail

In Scheduler Service:
Notification entity fields must be simplified because it no longer does sending logic.

Scheduler Service now should track only:
| Field       | Purpose             |
| ----------- | ------------------- |
| id          | notification id     |
| recipient   | email/mobile        |
| message     | what to send        |
| channel     | EMAIL/SMS/PUSH      |
| scheduledAt | when to schedule    |
| createdAt   | when added          |
| status      | PENDING → PUBLISHED |

Status enum should contain ONLY:
PENDING
PUBLISHED

No SENT or FAILED.

Fields to remove from Scheduler service:
sentAt
attempts

In Sender Service (NEW Microservice):

Sender Service now should have its own DB table:
| send_id | notification_id | attempt | lastAttemptAt | status | errorMessage |

And it manages:
attempt count
retries
exponential backoff
sentAt (delivery timestamp)
final status (SENT / FAILED)

Can you share ENUM between microservices?
❌ NO (never in real microservices)
Microservices are completely independent.
They do not share:
* database
* models/entities
* enums
* services
* repos
* modules

They communicate only through:
✔ JSON
✔ Kafka messages
✔ REST

So each microservice must define its own Status enum based on what it needs.

Next step: Add Sender Service database (DeliveryLog) + store SENT/FAILED notifications