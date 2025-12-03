Smart Notification Service

The application should:
1) Accept a request to schedule a notification in the future (POST /notify)
2) Periodically check or trigger notifications that are due and mark them as sent
3) List unsent notifications (GET /pending)

Spring Scheduling:-
This provides a scheduling mechanism that lets us run background tasks:
* @EnableScheduling --> turns on scheduling in the app
* @Scheduled --> runs a method periodically
* TaskScheduler --> schedules individual tasks at specific times

Dependencies:-
Create a Spring Boot Project with:
* Spring Web --> to expose REST endpoints
* Spring Data JPA --> to store notifications
* H2 Database --> an in-memory DB for quick testing
* Spring Boot Starter --> includes scheduling support.
Spring Scheduling is actually part of the spring-context module, which is already included transitively
when you add spring-boot-starter or spring-boot-starter-web. So you don’t need a separate dependency
for scheduling
* (Optional) Validation --> to check incoming request fields

NotificationApplication:-
@EnableScheduling :
* Spring scans for any beans or methods that use @Scheduled.
* It creates a background thread pool that runs those methods
* Later, while using TaskScheduler, we can inject our own scheduler bean with a custom pool size

Designing the Notification Entity (Database Model):
Data needed to represent a scheduled notification in a durable, production-like way.
* id - unique identifier
* recipient - email/phone
* channel - Notification type
* message - content
Use Instant datatype for all the three below time based variables. Instant always stores UTC time
(no timezone ambiguity). Best practice for distributed systems, since notifications may be scheduled from
users in different regions. {I used Instant instead of LocalDateTime to store timestamps in UTC,
ensuring time-based scheduling is consistent across servers and timezones}
* scheduledAt - when to send
* createdAt - when it was created
* sentAt - when it was sent
* status - Current state
* attempts - retry count

Later,
* priority (urgent notifications first)
* metadata (JSON details)
* errorMessage (why it failed)

Application.properties:-
1) spring.datasource.* :
This defines where the app connects to the database.
jdbc:h2:mem:notifs → creates an in-memory DB called notifs (disappears after app is stopped).
Ideal for development and testing.

DB_CLOSE_DELAY=-1 → keeps the DB alive as long as the app is running.

2) spring.jpa.*
Tells Hibernate (JPA provider) how to handle the entities.

spring.jpa.show-sql -->	Prints generated SQL queries in console.
spring.jpa.hibernate.ddl-auto=update --> Creates or updates DB schema automatically from your entities.
spring.jpa.database-platform --> Ensures Hibernate uses correct SQL dialect for H2.

3) spring.h2.console.*
Lets you open the DB in browser and visually inspect data.
Go to: http://localhost:8080/h2-console
JDBC URL: jdbc:h2:mem:notifs
Username: mobi
Password: (leave blank)

4) logging.level
These lines make Hibernate print detailed SQL + parameter bindings — great for debugging.

Repository layer (data access layer):-
To interact with the database (CRUD operations)
JpaRepository gives us all basic CRUD operations:save(), findAll(), findById(),...

@Repository --> marks it as a Spring-managed bean for persistence

findByStatusAndScheduledAtBefore() --> Spring Data JPA query (no SQL written manually). {I used derived
query methods from Spring Data JPA to avoid manual SQL and make the data layer clean and maintainable}
findBy  -->	Start of a query method
Status  -->	Matches field status
And	    --> Combines conditions
ScheduledAtBefore	--> Matches field scheduledAt + operator Before [Spring Data JPA looks for the field
scheduledAt inside your entity and recognizes Before as a comparison operator (less than).]
“Spring Data JPA supports derived query methods. The framework parses method names like findByStatusAndScheduledAtBefore
to automatically generate queries, where ScheduledAt matches the entity field, and Before is a keyword meaning ‘less than’.
This makes the repository layer declarative and reduces boilerplate SQL.”
SELECT * FROM notifications
WHERE status = 'PENDING'
  AND scheduled_at < :currentTime;


Service layer:-
To contain business logic for storing and fetching notifications

scheduleNotification() :
    * Used when the /notify API is called.
    * We simply save a new notification with status as PENDING and createdAt as current time in UTC

getPendingNotifications():
    * Used to filter and get the list of notifications of those status is PENDING and scheduledTime is less
    than or equal to LocalDatTime.now().
    * This ensures we only send what's due.

sendPendingNotifications():
    * This method is annotated with @Scheduled(fixedRate =10000) --> method runs every 10 seconds automatically.
    * Each run:
        1) Fetches pending notifications
        2) Logs the sending (Simulated now; we will add kafka/Email later)
        3) Marks them as sent
    {I used Spring’s @Scheduled annotation to implement a background job that checks the database every few
    seconds for due notifications. This design mimics a production-grade scheduler like Quartz or Kafka
    consumers but is simpler for a small service.}

Controller layer:-
When we expose our service as REST APIs and make the system testable end to end
This is the layer that connects backend logic with clients(Postman, frontend apps, mobile, etc.)
{I designed the controller to expose two REST endpoints: one for scheduling notifications and one for fetching
pending ones. The controller layer follows REST principles and delegates all logic to the service layer, keeping
it thin and focused on request handling. It returns ResponseEntity objects for clear HTTP semantics and can
easily be extended later with error handling and validation.}

@RestController
Combines @Controller + @ResponseBody. It tells Spring Boot: "All methods here will return JSON responses"

@RequestMapping("/api")
A base path -- all routes in this controller will start with /api

POST /notify    -->	Schedule a new notification     --> Takes JSON input and stores it in DB
GET /pending    -->	List all unsent notifications   -->	Returns notifications with PENDING status

@PostMapping("/notify")
* Accepts a Notification JSON object in the request body
* Delegates to notificationService.scheduleNotification()
* Returns the saved entity as JSON response

@GetMapping("/due")
* Fetches all the notifications with status PENDING and schedules time<=now
* Returns a list of pending notifications in JSON

@GetMapping("/pending")
* Fetches all unsent (PENDING) notifications (for admin/debugging), regardless of scheduled time.

Asynchronous Background Execution with @Async and Thread Pool:-
When sendPendingNotifications() job runs now, it sends each notification sequentially in a single thread:

for (Notification notif : dueList) {
    // send logic
}

That’s fine for testing, but it becomes a bottleneck when there are 1000+ pending notifications.
So we should:
1) Enable Spring async execution
    Enable Async in the Main Application
    @EnableAsync --> enables asynchronous method execution
* Create a custom thread pool for background tasks
* Send each notification in parallel without blocking the main scheduler thread

In main class or config, Spring did two key things internally:
1) It created a proxy (AOP proxy) around beans that have methods annotated with @Async.
2) When you call such a method (e.g. notificationSender.send(...)), instead of running it in the same thread,
Spring submits that task to an Executor (thread pool).

So instead of Main Thread -> executes send()
Main Thread → submits send() to Executor → returns immediately
Executor Thread → actually runs send()
That’s why the scheduler can continue instantly without waiting for each message to send — each one is being handled in the background.

2) Configure a Thread Pool Executor
This creates a small thread pool for async operations - in real systems, we can
scale it dynamically depending on CPU and I/O needs.
Created a new file for async operations (AsyncConfig)

You effectively told Spring with the taskExecutor bean:
“Use this pool of worker threads whenever you see a method marked @Async("notificationExecutor").”

What happens internally:
* Spring wraps your async method in a Runnable or Callable.
* Submits it to the pool using executor.submit(task).
* Each pool thread picks up a task and executes it independently.

So if your scheduler loop calls notificationSender.send() on 10 notifications in quick succession, you’ll see threads like:
notif-async-1 sending email A
notif-async-2 sending email B
notif-async-3 sending email C
...
— all happening concurrently.

3) Create a Dedicated Async Sender Class
Separate the “sending logic” from the scheduler.

4) Modify NotificationService to Use the Async Sender
Previous code:
// Background scheduler - runs every 10 seconds
    @Scheduled(fixedRate = 10000)
    public void sendPendingNotifications(){
        List<Notification> pendingList=getDueNotifications();

        for (Notification notif:pendingList){
            try {
                // simulate sending notification
                System.out.println("Sending to "+notif.getRecipient()+" via "+notif.getChannel()+
                        " | Message: "+notif.getMessage());

                notif.setStatus(Status.SENT);
                notif.setSentAt(Instant.now());
                notif.setAttempts(notif.getAttempts()+1);
            } catch (Exception e) {
                notif.setStatus(Status.FAILED);
                notif.setAttempts(notif.getAttempts()+1);
            }

            notificationRepository.save(notif);

            if(!pendingList.isEmpty()){
                System.out.println(" Processed "+pendingList.size()+" notifications at "+Instant.now());
            }
        }
    }

The @Scheduled(fixedRate = 10000) method still runs in a single background thread, managed by the Spring Scheduler.

It simply acts like a dispatcher:
* Every 10 seconds, it queries pending notifications
* For each one, it submits a job to the async executor

So one scheduler thread → many async worker threads.

Recap of What we’ve Achieved So Far:-
Now we have:

✅ A REST API (/api/notify, /api/bulk, /api/pending, /api/due)

✅ Database persistence for notifications

✅ Scheduler that checks for due notifications every few seconds

✅ Asynchronous (multi-threaded) processing of notifications via @Async

So the app now behaves like a mini notification dispatch system — it polls for due messages and hands them to workers that run independently.

Visualizing Thread execution (Timing + Concurrency)
Instrument the NotificationSender (or wherever you simulate “sending”) with timestamps, thread names, and a deliberate delay.
This way you’ll see threads overlapping in time.

You’ll notice:
* All threads start within milliseconds of each other.
* Each one completes ~3 seconds later — in parallel.
* If your pool size were smaller (say, 2), you’d see two start immediately and the rest queued until a thread frees up.
* This visually confirms real parallel execution.

@Scheduled  --> Triggers periodically   -->	Always runs on a single scheduler thread
@Async  -->	Executes a method in a background thread    -->	Uses a TaskExecutor (thread pool)
@EnableAsync    -->	Enables proxy creation  -->	Without it, @Async won’t work
Thread Pool -->	Manages concurrent threads  -->	Configurable size, queue, thread prefix
Transactional scope -->	Each @Async method runs in its own transaction (not shared) -->	Important when using databases
Exception Handling  -->	If the async method throws, it’s logged but not propagated to the caller    -->	Use AsyncUncaughtExceptionHandler if needed

Here are a few ways you can visually explore concurrency:
* Reduce thread pool size
In AsyncConfig, set corePoolSize=2.
→ You’ll see only 2 run at once, others start only after completion.

* Increase artificial delay
Change Thread.sleep(3000) to Thread.sleep(10000) and add 10 notifications.
→ Observe how scheduling overlaps across multiple rounds.

* Log thread pool saturation
Add counters to see how many tasks are waiting in queue.

RETRY + ERROR HANDLING + EXPONENTIAL BACKOFF
A real-world notification system never sends a notification only once.

If email/SMS provider fails…
If network timeout occurs…
If SMTP is temporarily down…
…It should retry.

Otherwise, users never receive the message.
This is why every production notification system (Swiggy, Amazon, Uber, Instagram, etc.) uses:
✔ Retry attempts
✔ Exponential backoff
✔ Permanent failure after max retries
✔ Optional dead-letter storage

When a notification fails:
* attempts++
* status = PENDING_RETRY (or keep PENDING but with next attempt time)
* scheduledAt = scheduledAt + backoff interval -> (so scheduler will try later)
* never retry forever → maxAttempts

When max attempts reached:
status = FAILED

entity already has:
* private int attempts;
* private Instant scheduledAt;
* private Status status;

Add * nextAttemptAt (optional)
But we can also reuse scheduledAt as “next run time”.
Now here, Reuse scheduledAt as nextRetryTime.

This keeps the DB clean.

Define Backoff Strategy (most important concept)
backoff = base * (2 ^ attempts)
base = 10 seconds

| Attempts | Wait Time              |
| -------- | ---------------------- |
| 0        | Immediately            |
| 1        | 10s                    |
| 2        | 20s                    |
| 3        | 40s                    |
| 4        | 80s                    |
| 5        | Stop retrying → FAILED |
This is called exponential backoff, used by Gmail, AWS SES, SNS, Twilio, etc.

✔ Why use exponential backoff?

* Avoids spamming email/SMS provider
* Gives network time to recover
* Standard design pattern used across distributed systems

✔ Why retry until attempts < MAX_ATTEMPTS?
Prevents infinite loops.

✔ Why update scheduledAt?
It’s the simplest way to schedule retry without adding new fields.

✔ Why status remains PENDING during retries?
Because it still has not succeeded or permanently failed.

✔ Why change to FAILED only after max attempts?
So that monitoring tools can track permanently failed items.

The system is now:
✔ Retry-capable
✔ Fault-tolerant
✔ Production-grade
✔ Interview-ready
✔ Clean and decoupled

Switching from Scheduler-in-Service → Kafka Producer/Consumer Architecture:
this is one of the MOST IMPORTANT steps in making your Notification System enterprise-level, and mastering
it will help you in System Design, Backend, and Microservices interviews.

What is Kafka? (Simple Explanation)
Apache Kafka is:
✔ A distributed event streaming platform
Think of it like a giant, super-fast message pipeline where you can push events, and other services can read them.

✔ Stores streams of events in topics
A topic is like a category:
notifications.send
payments.completed
orders.created

✔ Producers write messages
Your backend → Kafka topic

✔ Consumers read messages
Notification-sender service → reads from Kafka and executes logic.

✔ Kafka is FAST
It can handle millions of messages per second.

✔ Kafka is DURABLE
Messages are stored on disk and replicated across servers.

✔ Kafka is SCALABLE
You can add more consumers to process messages in parallel.

Why is Kafka used?
Companies like Netflix, Uber, Amazon, Swiggy use Kafka for:

1. Decoupling Microservices
Without Kafka:
Scheduler → send email → email API
Tightly coupled. If email API is down → everything fails.

With Kafka:
Scheduler → Kafka Topic → Email Sender Service
Producer doesn’t know who consumes.
Consumer doesn’t know who produced.
Perfect separation.

2. Asynchronous Processing
User hits: POST /notify
➡ Instead of sending email instantly
➡ We push message to Kafka
➡ Return 200 OK immediately
➡ Consumer handles it in background

✔ Faster APIs
✔ Better UX
✔ Better server performance

3. High Reliability (No Message Loss)
Kafka replicates messages across multiple servers.
Even if a service crashes, messages stay safe.

4. Horizontal Scalability
If you need to send 1 million notifications:
Just add more consumers:
consumer 1 → reads partition 0
consumer 2 → reads partition 1
consumer 3 → reads partition 2
Speed scales automatically.

5. Built-in Retry Handling
If a message fails processing:
* Consumer retries
* Or message goes to dead-letter topic
* Or custom retry queues
Kafka is BUILT for reliable delivery.

Why Kafka Makes Notification Systems Production-Ready
A real company (Swiggy, Zomato, Razorpay, Amazon, Meesho) never sends notifications directly.
They follow this pattern:
User request → Notification Service → Kafka
Kafka → Notification Worker Microservice → email/SMS provider

This gives:
✔ No load on APIs
✔ High throughput
✔ Scalable message sending
✔ Reliable retries
✔ Separation of concerns
✔ Better observability

Current Architecture (Before Kafka)
API → DB → @Scheduled in the same service → sends email
Problems:
❌ tightly coupled
❌ scheduler + email sending inside same codebase
❌ hard to scale
❌ if you need 5 workers → no easy way
❌ not enterprise-grade

NEW Architecture — Kafka Event-Driven
                        ┌─────────────────────────┐
                        │ Smart Notification API  │
                        │ (schedules to DB)       │
                        └───────────┬─────────────┘
                                    │
                                    ▼
                         ┌─────────────────────┐
                         │ Scheduler Service   │
                         │ publishes "due"     │
                         │ notifications       │
                         └───────────┬─────────┘
                                     │ Kafka Topic
                                     ▼
                           ┌────────────────────┐
                           │ Notification Sender│
                           │ consumes messages  │
                           │ sends email/SMS    │
                           └────────────────────┘

Add Kafka to Notification Service

This includes:
✔ Kafka dependency
✔ Kafka configuration
✔ KafkaTemplate producer
✔ Publish message when NOTIFICATION is due
The scheduler will NO LONGER send notifications.
It will ONLY publish payload to Kafka

Create a New Microservice: Notification Worker

This service will:
✔ Consume from Kafka topic
✔ Process message
✔ Send EMAIL/SMS
✔ Update DB status to SENT or FAILED
✔ Apply retry logic on consumer side
This microservice will be independent.

Replace your in-memory threads with Kafka controlled parallelism

Kafka automatically spreads messages across partitions, giving:
✔ multiple consumers
✔ concurrency
✔ parallel processing
So you no longer write your own thread logic.

Deep Interview Insight: What Problem Did Kafka Fix?
Your original system used Java threads:
ExecutorService executor = Executors.newFixedThreadPool(5);
But thread pools have limitations:
* Bound to one JVM
* Hard to scale horizontally
* Hard to recover after crash
* No persistence
* No message replay

Kafka solves all these:
| Problem            | Kafka Solution                |
| ------------------ | ----------------------------- |
| local threads only | distributed consumers         |
| crash = lost tasks | stored on disk                |
| no replay          | offset-based replay           |
| no scalability     | partitions scale horizontally |

Add Kafka Producer and explain the whole picture (why, how, configs, how to run & test).
1) Add spring-kafka dependency to the notification service.
2) Add Kafka producer configuration (KafkaTemplate<String, Object> with JSON serializer). Add DTO
Why DTO: keep messages small, stable, and independent of JPA internals. For versioning, add schemaVersion later.
Modify status enum (optional improvement) PENDING, DUE, PUBLISHED, SENT, FAILED
It’s helpful to add a state that indicates a message was published to Kafka:
PUBLISHED helps you audit which items were handed to Kafka; the worker will set SENT or FAILED.
3) Change scheduler to publish due notifications to a Kafka topic (and mark DB status accordingly). Modified publishDueNotifications() to send the NotificationMessage to kafka
and also created KafkaProducerConfig

Now separate microservice for kafkaConsumer to send the due notifications.

What is a Microservice?
A microservice is a small, independent application that:
* Runs on its own
* Has its own database
* Can be deployed separately
* Talks to other services through APIs or Kafka

Why do companies use microservices?
Because they give:
* Better scalability
* Better fault isolation
* Faster development
* Independent deployment
* Easy team ownership

Imagine Notification, User, Order, Billing, Analytics as separate services.
If Notification fails, Order still runs.

This Project Architecture (Realistic System Design)

We will build 3 microservices:
1️⃣ Notification Scheduler Service
Your current service → stores notifications & publishes due messages to Kafka.

2️⃣ Notification Sender Service
Consumes messages from Kafka and delivers emails/SMS/push.

3️⃣ User/Orchestrator Service
Clients call this service → it validates input → passes request to Notification Scheduler.

Kafka sits in the middle as a message broker.
Client → UserService → NotificationScheduler → Kafka → NotificationSender
This is a production-style event-driven microservices architecture.

How to Create a Microservice in IntelliJ
Create New Spring Boot Project - notification-sender-service
Following requirements and dependencies and extracted it:
Project:
Maven Language: Java, Spring Boot: latest stable (3.x)
Dependencies: Spring Web, Spring Data JPA, Lombok, Validation, Spring for Apache Kafka, H2

Open the project in different window.

4) Provide Docker Compose to run Kafka + Zookeeper locally.
5) Show how to create topic and test with a console consumer.
6) Outline the Notification Worker microservice (consumer) that will read messages and perform sends.
7) Uploaded/log image (your earlier screenshot) is available at: sandbox:/mnt/data/afbf9b26-6ea1-4a0d-9e80-817eaa60e5ed.png
