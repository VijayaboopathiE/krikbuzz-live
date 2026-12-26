# Krikbuzz Live — System Architecture

## 1. Architecture Overview

Krikbuzz Live uses a layered Spring Boot backend, a React web client, PostgreSQL persistence and WebSocket communication.

The application separates match simulation, data persistence, user authentication, AI processing and real-time delivery.

## 2. System Architecture Diagram

```mermaid
flowchart TD
    User[Cricket Fan]
    Admin[Administrator]

    User --> UI
    Admin --> UI

    UI[React Frontend - Vercel]

    UI -->|HTTPS| API
    UI <-->|WebSocket| WS

    API[Spring Boot REST API]
    WS[WebSocket Hub]

    API --> Security
    Security[Spring Security and JWT]

    Security --> Auth[Authentication Service]
    Security --> Match[Match Service]
    Security --> Prediction[Prediction Service]
    Security --> Chat[Chat Service]
    Security --> Ask[Ask Service]
    Security -->|Admin only| Simulator

    Scheduler[Match Scheduler]
    Scheduler -->|Every 2 seconds| Simulator

    Simulator[Ball Simulator]

    Simulator -->|Persist delivery| DB
    Simulator -->|Committed ball event| WS
    Simulator -->|Completed over| Prediction
    Simulator --> Commentary

    Commentary[Async Commentary Service]

    Auth --> DB
    Match --> DB
    Prediction --> DB
    Chat --> DB
    Ask --> DB
    Commentary --> DB

    DB[(Neon PostgreSQL)]

    DB -->|Missed delivery replay| WS

    Chat --> Moderation[Moderation Service]

    Moderation --> AI
    Commentary -->|Optional templates| AI
    Ask -->|Question classification| AI

    AI[Google Gemini API]

    Commentary --> WS
    Chat --> WS
    Prediction --> Leaderboard[Leaderboard Service]
    Leaderboard --> WS
```

## 3. Backend Architecture

The backend follows a layered architecture.

| Layer | Responsibility |
|---|---|
| Controller | Receive HTTP requests and return responses |
| DTO | Define request and response structures |
| Service | Implement business rules |
| Repository | Access persistent data |
| Entity | Represent persisted database records |
| Security | Authentication and authorization |
| Simulator | Generate cricket deliveries |
| WebSocket | Manage live connections and broadcasts |
| Exception | Provide consistent error responses |

## 4. Database Design

PostgreSQL stores cricket match information, user accounts, deliveries, predictions and chat messages.

### Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ PREDICTIONS : submits
    USERS ||--o{ CHAT_MESSAGES : sends

    MATCHES ||--o{ PLAYERS : contains
    MATCHES ||--o{ INNINGS : contains
    MATCHES ||--o{ BALLS : records
    MATCHES ||--o{ CHAT_MESSAGES : receives

    INNINGS ||--o{ BALLS : contains
    INNINGS ||--o{ PREDICTIONS : receives

    PLAYERS ||--o{ BALLS : participates

    USERS {
        bigint id PK
        string name
        string email UK
        string password_hash
        string role
        timestamp created_at
    }

    MATCHES {
        string id PK
        string team_a
        string team_b
        string match_type
        string venue
        int total_overs
        int current_innings
        string status
        bigint last_sequence
        bigint match_cycle
        bigint version
    }

    PLAYERS {
        bigint id PK
        string match_id FK
        string name
        string team_name
        string player_role
        int batting_order
    }

    INNINGS {
        bigint id PK
        string match_id FK
        bigint match_cycle
        int innings_number
        string batting_team
        string bowling_team
        int runs
        int wickets
        int legal_balls
        int extras
        int target
        boolean completed
    }

    BALLS {
        bigint id PK
        string match_id FK
        bigint innings_id FK
        bigint seq
        int over_number
        int ball_number
        bigint batter_id FK
        bigint non_striker_id FK
        bigint bowler_id FK
        int bat_runs
        int extra_runs
        string extra_type
        boolean wicket
        int score_after
        int wickets_after
        int legal_balls_after
        string commentary
    }

    PREDICTIONS {
        bigint id PK
        bigint user_id FK
        bigint innings_id FK
        int over_number
        string bucket
        int points
        timestamp created_at
    }

    CHAT_MESSAGES {
        bigint id PK
        bigint user_id FK
        string match_id FK
        string text
        timestamp created_at
    }
```

The diagram shows the main persisted fields.

### Data Integrity

| Table | Constraint |
|---|---|
| users | Unique email |
| balls | Unique match ID and sequence number |
| innings | Unique match ID, match cycle and innings number |
| predictions | Unique user ID, innings ID and over number |

Database constraints protect against duplicate deliveries and predictions.

## 5. Authentication and Authorization

Authentication uses stateless JWT-based security.

```mermaid
sequenceDiagram
    participant Client
    participant AuthController
    participant AuthService
    participant Database
    participant JwtService

    Client->>AuthController: Login request
    AuthController->>AuthService: Validate credentials
    AuthService->>Database: Find user by email
    Database-->>AuthService: User record
    AuthService->>AuthService: Verify BCrypt password
    AuthService->>JwtService: Generate signed JWT
    JwtService-->>AuthService: Token with role
    AuthService-->>Client: Token and user details
```

Passwords are stored using BCrypt hashing.

JWTs include the user ID, assigned role, issued time and expiration time.

The frontend stores the session token in sessionStorage.

Spring Security validates the token and enforces role permissions on protected endpoints.

The ADMIN role cannot be selected during public registration.

## 6. Ball Simulation

The MatchScheduler triggers BallSimulator every two seconds.

Each simulation performs the following operations:

1. Acquire a database write lock on the match.
2. Retrieve the current innings.
3. Determine the batter, non-striker and bowler.
4. Generate a delivery outcome.
5. Update runs, wickets and extras.
6. Increment the legal-ball count when applicable.
7. Assign the next sequence number.
8. Persist the delivery.
9. Score predictions when an over finishes.
10. Handle innings completion or match restart.
11. Commit the transaction.
12. Broadcast the delivery.
13. Queue commentary generation.

Manual admin simulation uses the same simulation service.

## 7. Real-Time Delivery and Recovery

Each ball receives a monotonically increasing sequence number.

The sequence continues across match cycles.

```mermaid
sequenceDiagram
    participant Client
    participant WebSocket
    participant Database
    participant Simulator

    Client->>WebSocket: Connect with since=232
    WebSocket->>Database: Read latest sequence
    Database-->>WebSocket: Latest sequence 238
    WebSocket->>Database: Retrieve 233 through 238
    Database-->>WebSocket: Ordered deliveries
    WebSocket-->>Client: Replay missed deliveries
    Simulator->>WebSocket: New ball 239
    WebSocket-->>Client: Live ball 239
    Simulator->>WebSocket: New ball 240
    WebSocket-->>Client: Live ball 240
```

### Recovery strategy

- The client remembers the latest received sequence.
- Reconnection includes the last sequence.
- Historical deliveries are retrieved in ascending order.
- Replay queries process up to 200 deliveries per page.
- Each client has its own ordered writer queue.
- Live deliveries wait behind replay tasks.
- Duplicate sequences are ignored.
- Sequence gaps initiate reconnection.

The frontend also reloads match history when the feed becomes unresponsive.

Chat and leaderboard history are retrieved separately through REST endpoints.

## 8. Prediction Processing

Predictions are accepted for the next eligible over.

The prediction service acquires a match-level database lock to coordinate predictions with simulation.

A prediction becomes locked once its target over starts.

When six legal deliveries are completed, the service calculates the total runs in the over, including extras.

| Bucket distance | Points |
|---|---:|
| 0 | 10 |
| 1 | 3 |
| 2 | 0 |

Only unscored predictions are processed.

The leaderboard aggregates scored predictions belonging to the current match cycle.

## 9. AI Architecture

### Commentary

Commentary generation is executed through a separate thread pool.

The service determines the delivery outcome and retrieves a cached commentary template when available.

When Gemini commentary is enabled, new templates can be generated using the delivery outcome.

Actual player names are inserted by the backend.

Fallback commentary is used when AI generation is unavailable or disabled.

The ball broadcast does not wait for an AI response.

### Grounded Q&A

```mermaid
flowchart TD
    Q[User question] --> F[Retrieve verified match facts]
    F --> C{Question classification}
    C -->|Known local pattern| L[Local category]
    C -->|Model classification| G[Gemini category]
    L --> V{Available fact?}
    G --> V
    V -->|Yes| A[Return stored match answer]
    V -->|No| R[Return controlled refusal]
```

AskService retrieves match facts using a read-only transaction with repeatable-read isolation.

Available information includes:

- Current score
- Current batters
- Top scorer
- Wickets
- Overs
- Run rate
- Extras
- Target
- Batting and bowling teams
- Runs required
- Venue
- Match type

Gemini receives the available category names and user question.

The backend selects the answer from the verified facts map.

This design prevents generated numerical statistics from being returned directly to the user.

### Chat moderation

ChatService applies user-level rate limiting before requesting AI moderation.

Only messages classified as ALLOW are stored.

Blocked content receives HTTP 422.

An unavailable moderation service returns HTTP 503.

## 10. API Contract

The production API origin is:

```text
https://krikbuzz-live-n79g.onrender.com
```

Replace `:id` with the match ID `demo`.

| Method | Endpoint | Access |
|---|---|---|
| GET | /api/health | Public |
| POST | /api/auth/signup | Public |
| POST | /api/auth/login | Public |
| GET | /api/matches | Public |
| GET | /api/matches/:id | Public |
| GET | /api/matches/:id/balls?since=0 | Public |
| GET | /api/matches/:id/scoreboard | Authenticated |
| POST | /api/matches/:id/predictions | FAN, ADMIN |
| GET | /api/matches/:id/leaderboard | Public |
| GET | /api/matches/:id/chat | Public |
| POST | /api/matches/:id/chat | FAN, ADMIN |
| POST | /api/matches/:id/ask | FAN, ADMIN |
| POST | /api/matches/:id/simulate | ADMIN |
| WebSocket | /ws?matchId=demo&since=0 | Public |

Protected requests require a Bearer token.

```text
Authorization: Bearer <JWT>
```

### Prediction request

```json
{
  "innings": 1,
  "over": 5,
  "bucket": "6-10"
}
```

The innings and over must match the current prediction window.

### Chat request

```json
{
  "text": "India will win!"
}
```

### Ask request

```json
{
  "question": "Who is the top scorer?"
}
```

## 11. Technical Decisions and Trade-offs

| Decision | Benefit | Trade-off |
|---|---|---|
| PostgreSQL | Transactions and reliable persistence | Increasing historical storage |
| WebSockets | Low-latency server push | Persistent connection management |
| JWT | Stateless authentication | Role changes require a fresh token |
| Database locking | Consistent simulation and predictions | Concurrent writes are serialized |
| Asynchronous commentary | Protects delivery latency | Commentary may arrive later |
| Cached AI templates | Reduces latency and API usage | Repeated commentary phrasing |
| In-memory rate limiting | Simple and fast | Limits reset on restart |
| Single backend instance | Straightforward deployment | Limited horizontal scalability |

## 12. Scaling to 100,000 Fans

The current architecture targets a single application instance.

At 100,000 concurrent users, likely bottlenecks include:

- WebSocket connection memory
- Per-client writer threads and queues
- Outbound network bandwidth
- Database replay traffic
- AI request quotas
- Concurrent leaderboard calculations

A larger deployment would introduce:

1. Multiple WebSocket gateway instances.
2. Redis Pub/Sub for distributing match events.
3. A single elected simulator to prevent duplicate generation.
4. Shared rate limiting through Redis.
5. Non-blocking socket writers.
6. Cached match snapshots.
7. Database partitioning and retention policies.
8. Dedicated asynchronous AI workers.

PostgreSQL would remain the authoritative source of historical deliveries.

## 13. Deployment Architecture

| Service | Responsibility |
|---|---|
| Vercel | React frontend hosting |
| Render | Dockerized Spring Boot application |
| Neon | Persistent PostgreSQL database |
| Gemini | AI moderation, classification and optional commentary |

HTTPS and secure WebSockets are used in production.

Sensitive credentials are provided through backend environment variables.