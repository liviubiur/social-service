# Social Platform Backend Service
Backend service for a social network system, focused on performance, clean design, and low-level control over database interactions.

---

## Overview

- Efficient relational database design
- Optimized SQL queries
- Clean API design
- Fraud detection logic
- Avoiding ORM abstractions (no Hibernate/JPA)

The system allows users to visit and like other user profiles while tracking behavior for fraud detection.

---

## Tech Stack

- Java 25
- Spring Boot 4
- Spring Web (REST APIs)
- Spring JDBC (no ORM)
- PostgreSQL / H2 (runtime)
- Jackson (JSON serialization)
- Spring Validation
- Spring Actuator
- Mockito (testing)

---

## Features

### User Profiles
- Stores basic user data (name, age, etc.)
- Supports extensible/custom fields

### Profile Visits
- Tracks when a user visits another user’s profile

### Likes
- Tracks when a user likes another user

### Fraud Detection
A user is marked as fraudulent if:
- They perform 100 visits + likes
- Within the first 10 minutes

### Bulk Insert Support
- Efficient batch insertion using JDBC (no ORM)

---

## Database Design

The system uses a relational database with a focus on performance.

### Suggested Tables

- user_profiles
- profile_visits
- profile_likes

### Notes

- Indexed foreign keys for fast lookups
- Designed for high read/write efficiency
- Avoids ORM overhead

---

## Fraud Detection Logic

Fraud detection is triggered when:

- A user performs ≥ 100 actions (visits + likes)
- Within 10 minutes from their first recorded action

When detected:
- The user is flagged as fraud

---

## 1. Why would be a good idea to decompose the Monolith?

The monolith handles a diverse set of responsibilities: user identity, social interactions (visits, likes), fraud detection, and community automation. Each of these has different scaling characteristics, release cadences, and failure modes. At 50 million requests/day and 250 million DB queries/day, the bottleneck profile of the fraud detection engine differs fundamentally from that of profile reads.

---

## 2. Proposed Service Boundaries

```
┌─────────────────────────────────────────────────────────────────────┐
│                          API Gateway                                │
│                (auth, rate limiting, routing)                       │
└──────────┬────────────────────┬──────────────────┬──────────────────┘
           │                    │                  │
    ┌──────▼──────┐    ┌────────▼───────┐   ┌──────▼───────┐
    │  User       │    │  Interaction   │   │  Fraud       │
    │  Service    │    │  Service       │   │  Service     │
    │             │    │  (visits/likes)│   │              │
    └──────┬──────┘    └────────┬───────┘   └──────┬───────┘
           │                    │                  │
           └────────────────────┴──────────────────┘
                                │
                    ┌───────────▼───────────┐
                    │   Message Broker      │
                    │   (Pub/Sub or Kafka)  │
                    └───────────────────────┘
```

### 2.1 User Service
**Responsibility:** User registration, profile management, bulk creation.  
**Database:** Cloud SQL — relational, strong consistency required for identity.  
**API:**
- `POST /users` — create profile
- `GET  /users/{id}` — fetch profile
- `POST /users/bulk` — batch create
- `POST /users/{id}/fraud` — internal endpoint, called by Fraud Service only

**Key design decisions:**
- Owns the `fraud` flag on the user record
- Exposes a dedicated internal `POST /users/{id}/fraud` endpoint (not public) for the Fraud Service to call
- Publishes a `UserFraudStatusChanged` domain event to the message broker whenever fraud status changes

---

### 2.2 Interaction Service
**Responsibility:** Recording profile visits and likes. Does not evaluate fraud, it simply emits events.  
**Database:** Cloud SQL with read replicas (write-heavy, read-heavy for visitor lists).  
**API:**
- `POST /user/visit` — record visit (checks fraud status via User Service cache or event-sourced local state)
- `POST /user/like` — record like
- `GET  /user/{id}/visitors` — paginated visitor list

**Key design decisions:**
- On every write, publishes an `InteractionRecorded` event (containing `userId`, `interactionType`, `targetId`, `timestamp`) to the broker
- Maintains a **local read-through cache** (Redis) of fraud flags per user, updated by consuming `UserFraudStatusChanged` events to avoid a synchronous HTTP call to User Service on every write
- The fraud flag check on the write path is **eventually consistent** by design

---

### 2.3 Fraud Service
**Responsibility:** Consumes `InteractionRecorded` events, evaluates the fraud rule, and marks users as fraud if thresholds are exceeded.  
**Database:** Redis and Cloud SQL (audit log of fraud decisions).  
**No public API** — operates purely as an event consumer/producer.

**Internal flow:**
1. Consume `InteractionRecorded` event
2. Increment per-user interaction counters in Redis (using sliding window TTL of 10 minutes from account creation)
3. If `visits >= 100 AND likes >= 100` within the window → call User Service `POST /users/{id}/fraud`
4. User Service updates DB and publishes `UserFraudStatusChanged` event
5. Interaction Service consumes the event and updates its local fraud flag cache

---

## 3. APIs and Data Flow

### 3.1 Visit Write Path (detailed)

```
Client
  │
  ▼
API Gateway ──► Interaction Service
                     │
                     ├── 1. Check local Redis cache for visitor's fraud flag
                     │       └─ if fraud → 403 Forbidden (fast path, no DB)
                     │
                     ├── 2. Write visit to Cloud SQL
                     │
                     ├── 3. Return 201 Created to client
                     │
                     └── 4. Publish InteractionRecorded event (async, fire-and-forget)
                                  │
                                  ▼
                           Fraud Service
                                  │
                                  ├── 5. Increment Redis counters
                                  │
                                  └── 6. If threshold met →
                                              │
                                              ▼
                                        User Service POST /users/{id}/fraud
                                              │
                                              └── 7. Publish UserFraudStatusChanged
                                                            │
                                                            ▼
                                                  Interaction Service (updates Redis cache)
```

### 3.2 Visitor List Query Path

```
Client
  │
  ▼
API Gateway ──► Interaction Service
                     │
                     └── Query Cloud SQL (idx_visits_visited_at used)
                              └── Return paginated result
```

---

## 4. API Versioning Strategy

**URL-based versioning** (`/api/v1/...`) is used at the API Gateway level. This approach is:
- Unambiguous — clients know exactly which contract they are bound to
- Easy to route at the gateway without header inspection
- Compatible with OpenAPI documentation tooling

**Versioning rules:**
- Breaking changes (removed fields, changed semantics) → bump to `/api/v2/...`, run both versions in parallel for a deprecation period (minimum 3 months)
- Additive changes (new optional fields) → no version bump, document in changelog
- Internal service-to-service APIs (e.g. `POST /users/{id}/fraud`) are versioned independently and treated as private contracts — only the owning service may call them

---

## 5. Circuit Breaking

Each service wraps outbound HTTP calls (e.g. Interaction Service calling User Service) with **Resilience4j CircuitBreaker**:

```java
@CircuitBreaker(name = "userService", fallbackMethod = "fraudCheckFallback")
public boolean isUserFraud(String userId) {
    return userServiceClient.getFraudStatus(userId);
}

// Fallback: assume non-fraud, allow action, log warning
public boolean fraudCheckFallback(String userId, Exception ex) {
    log.warn("User Service circuit open for userId={}, defaulting to non-fraud", userId);
    return false;
}
```

**Configuration:**
- `slidingWindowSize = 10` requests
- `failureRateThreshold = 50%` → open circuit
- `waitDurationInOpenState = 30s` → half-open after 30 seconds
- `permittedCallsInHalfOpenState = 3`

**Note:** In the Interaction Service, the primary fraud check is the **local Redis cache** (populated by events), so the circuit breaker on the User Service HTTP call only matters during cache cold-start or cache invalidation gaps. In steady state, the circuit breaker is never exercised.

---

## 6. Eventual Consistency and Fraud State Propagation

This is the most nuanced part of the architecture.

### 6.1 The Problem

When the Fraud Service marks a user as fraudulent:
1. The User Service updates its database immediately (strong consistency within the User Service)
2. A `UserFraudStatusChanged` event is published to the broker
3. The Interaction Service consumes the event and updates its Redis cache
4. **Gap:** between step 1 and step 4, the Interaction Service may still allow the fraudulent user to perform actions

### 6.2 Accepted Trade-off

This gap is a deliberate trade-off. **Prohibiting all actions until all services are consistent would require distributed locking, which kills throughput at 50M requests/day.**

The window of inconsistency is bounded by message broker latency (typically < 100ms in Cloud Pub/Sub). A user who is flagged as fraud cannot realistically cause significant harm in a sub-second window — and any interactions performed in that window are recorded with timestamps and can be retroactively voided.

### 6.3 Mitigation Strategies

**Strategy A — Optimistic blocking with a grace period:**  
On the first `InteractionRecorded` event that triggers a fraud flag, the Fraud Service writes to Redis immediately (before calling User Service), giving Interaction Service a near-real-time fraud flag. This shortens the gap to broker round-trip time rather than the full HTTP + DB write cycle.

**Strategy B — Tombstone / invalidation pattern:**  
Instead of pushing the new fraud status, the `UserFraudStatusChanged` event *invalidates* the Interaction Service cache entry. The next interaction check is forced to fetch the latest status synchronously — paying the latency once, then caching the result.

**Strategy C — Interaction Service fence tokens:**  
When the fraud flag changes, a `fenceToken` (incrementing version) is embedded in the event. The Interaction Service refuses to process any interaction whose `userId` has a `fenceToken` that lags behind the current known token. This is the strongest consistency guarantee short of a distributed lock.

### 6.4 Recommended Approach

**Use Strategy A for speed + Strategy B for correctness:**
1. Fraud Service writes to a shared Redis key `fraud:{userId}` immediately upon detection
2. Interaction Service checks this key before writing (cache-aside, TTL = 1 hour, refreshed on each `UserFraudStatusChanged` event)
3. On cache miss, fall back to User Service HTTP call (circuit-breaker-protected)

This gives us:
- **< 100ms propagation** in the happy path
- **Strong eventual consistency** — no fraudulent user can act indefinitely even if the broker is delayed
- **No distributed locks** — the system remains highly available

### 6.5 Event Schema (`UserFraudStatusChanged`)

```json
{
  "eventId": "uuid",
  "eventType": "UserFraudStatusChanged",
  "userId": "uuid",
  "fraudStatus": true,
  "detectedAt": "2024-04-01T12:00:00.000Z",
  "reason": "VISIT_LIKE_THRESHOLD_EXCEEDED",
  "schemaVersion": 1
}
```

Events are published to a Pub/Sub topic with **at-least-once delivery**. Consumers must be idempotent.

---

## 7. Data Ownership and Isolation

| Data                        | Owner Service        | Shared Via                  |
|-----------------------------|----------------------|-----------------------------|
| User profile, fraud flag    | User Service         | Events + internal API       |
| Visit records               | Interaction Service  | Events (analytics)          |
| Like records                | Interaction Service  | Events (analytics)          |
| Fraud counters (ephemeral)  | Fraud Service        | Not shared — internal only  |
| Fraud audit log             | Fraud Service        | Internal read API           |

Services **never share databases**. Cross-service data access always goes through APIs or events.

