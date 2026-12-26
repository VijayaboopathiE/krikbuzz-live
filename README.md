# 🏏 Krikbuzz Live

A mobile-first, real-time cricket match centre built for the India AI Open 2026 — Round 2, Full Stack Developer track.

Krikbuzz Live allows fans to follow a simulated cricket match, receive ball-by-ball updates, participate in predictions, interact through moderated fan chat and ask questions about the ongoing match.

## Live Application

| Resource | Link |
|---|---|
| Live Website | [Krikbuzz Live](https://krikbuzz-live-rust-six.vercel.app/) |
| Backend | [Render API](https://krikbuzz-live-n79g.onrender.com) |
| Health Check | [API Health](https://krikbuzz-live-n79g.onrender.com/api/health) |
| Demo Match | [Match API](https://krikbuzz-live-n79g.onrender.com/api/matches/demo) |
| Architecture | [ARCHITECTURE.md](ARCHITECTURE.md) |

The backend runs on Render's free tier. The first request after inactivity may take longer while the server starts.

## Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React 19, Vite, JavaScript |
| Styling | CSS3, Lucide React |
| Backend | Java 17, Spring Boot 4.2.1 |
| Database | PostgreSQL, Neon |
| Persistence | Spring Data JPA, Hibernate |
| Authentication | Spring Security, JWT, BCrypt |
| Real-time communication | Native WebSockets |
| AI integration | Google Gemini 3.1 Flash Lite |
| Testing | JUnit, Mockito, MockMvc, Postman |
| Deployment | Vercel, Render, Docker |
| Version control | Git, GitHub |

## Features and Implementation Status

| ID | Feature | Status |
|---|---|---|
| M1 | User registration and login | Implemented |
| M1 | JWT authentication and server-side roles | Implemented |
| M2 | Automatic cricket match simulator | Implemented |
| M2 | Live scoreboard and batting statistics | Implemented |
| M2 | Legal deliveries, wides and no-balls | Implemented |
| M3 | WebSocket broadcasting | Implemented |
| M3 | Reconnection and missed-ball recovery | Implemented |
| M4 | Over-based predictions | Implemented |
| M4 | Prediction locking and scoring | Implemented |
| M4 | Live leaderboard | Implemented |
| M5 | Real-time fan chat | Implemented |
| M5 | Chat rate limiting | Implemented |
| M5 | AI content moderation | Implemented |
| M6 | Asynchronous AI commentary | Implemented, configurable |
| M6 | Grounded cricket Q&A | Implemented |
| M7 | Responsive mobile-first interface | Implemented |
| M7 | Loading, empty and error states | Implemented |
| Extra | Role-based admin dashboard | Implemented |
| Extra | Manual ball simulation | Implemented |

### Additional scope

The Schedule page combines the live demo match with sample upcoming fixtures.

Multi-instance Redis broadcasting, AI innings summaries, offline scorecards, voice input and push notifications are outside the current implementation.

## Live Match Simulation

The application automatically initializes a demo T20 match.

| Property | Value |
|---|---|
| Match ID | demo |
| Team A | India |
| Team B | Australia |
| Match type | T20 |
| Overs | 20 per innings |
| Venue | M. A. Chidambaram Stadium, Chennai |
| Simulation interval | 2 seconds |

The simulator handles:

- Runs and boundaries
- Wickets and extras
- Strike rotation
- Legal delivery counting
- Over completion
- Innings transitions
- Target calculation
- Automatic match restart
- Continuous delivery sequence numbers

Every generated delivery is persisted in PostgreSQL.

## Authentication and Test Logins

### Guest

No login is required to view live scores, commentary, match information and rankings.

### Fan

Use the Sign up button to create a test account.

Example registration details:

| Field | Example |
|---|---|
| Name | Test Fan |
| Email | reviewer@example.com |
| Password | Choose a unique password with at least 8 characters |

Use an unused email address when registering.

All newly registered users receive the FAN role.

A fan can:

- View live match updates
- Submit predictions
- Participate in fan chat
- Access the AI assistant
- View leaderboard rankings

### Admin

The application uses the same login page for fans and administrators.

Administrators receive additional controls through their assigned role.

For local testing, register a separate account and execute the following query against your local PostgreSQL database.

```sql
UPDATE users
SET role = 'ADMIN'
WHERE email = 'admin@example.com'
AND role = 'FAN'
RETURNING id, role;
```

Replace the email with the registered test account email.

Log out and log in again to receive a JWT containing the updated role.

The admin dashboard provides:

- Match status
- Current innings
- Live score
- Current overs
- Match cycle
- Last delivery sequence
- WebSocket connection status
- Manual extra-ball simulation

Production administrator credentials are not included in this repository.

### Role Permissions

| Feature | Guest | FAN | ADMIN |
|---|---|---|---|
| Live match | Yes | Yes | Yes |
| Schedule | Yes | Yes | Yes |
| Leaderboard | Yes | Yes | Yes |
| Send chat messages | No | Yes | Yes |
| Submit predictions | No | Yes | Yes |
| Ask match questions | No | Yes | Yes |
| Admin dashboard | No | No | Yes |
| Manual simulation | No | No | Yes |

Spring Security independently enforces protected API permissions.

## Local Development Setup

### Prerequisites

- Java JDK 17
- Node.js 22.12 or later
- npm
- PostgreSQL
- Git
- Gemini API key

The Maven wrapper is included.

### 1. Clone the repository

```bash
git clone https://github.com/VijayaboopathiE/krikbuzz-live.git
cd krikbuzz-live
```

### 2. Create a PostgreSQL database

Execute the following SQL in pgAdmin or psql.

```sql
CREATE DATABASE krikbuzz_db;
```

Hibernate manages the database schema during application startup.

### 3. Configure environment variables

Refer to the [.env.example](.env.example) file.

| Variable | Description |
|---|---|
| PORT | Backend server port |
| DB_URL | PostgreSQL JDBC connection URL |
| DB_USERNAME | Database username |
| DB_PASSWORD | Database password |
| JWT_SECRET | Base64-encoded signing secret |
| GEMINI_API_KEY | Google Gemini API key |
| GEMINI_COMMENTARY_ENABLED | Enable AI commentary templates |
| ALLOWED_ORIGINS | Allowed frontend origins |
| VITE_API_BASE_URL | Frontend API origin |

Generate a JWT signing secret using Node.js.

```bash
node -e "console.log(require('node:crypto').randomBytes(32).toString('base64'))"
```

The JWT signing secret must decode to at least 32 bytes.

### 4. Run the backend

From the repository root, create a local configuration file.

```powershell
Copy-Item .env.example backend/.env
```

Fill in the backend credentials inside `backend/.env`.

Run the following commands in PowerShell to load the backend environment variables and start Spring Boot.

```powershell
Set-Location backend

Get-Content .env | ForEach-Object {
    if ($_ -match '^([A-Z_]+)=(.*)$') {
        [Environment]::SetEnvironmentVariable(
            $Matches[1],
            $Matches[2],
            'Process'
        )
    }
}

.\mvnw.cmd spring-boot:run
```

Alternatively, configure the environment variables in the IntelliJ IDEA Run Configuration.

Backend URL:

```text
http://localhost:8080
```

Health check:

```text
http://localhost:8080/api/health
```

Expected response:

```json
{
  "status": "ok"
}
```

### 5. Run the frontend

Open another terminal from the repository root.

```bash
cd frontend
npm ci
npm run dev
```

Frontend URL:

```text
http://localhost:5173
```

The development client uses localhost:8080 by default.

To use another backend, create `frontend/.env.local` with the required public API origin.

```env
VITE_API_BASE_URL=http://localhost:8080
```

Never place backend secrets inside Vite environment variables.

## Prediction System

Fans can submit one prediction for the next available over before the over begins.

Available prediction buckets:

| Bucket | Runs |
|---|---|
| 0-5 | Zero to five runs |
| 6-10 | Six to ten runs |
| 11+ | Eleven or more runs |

### Scoring

| Prediction result | Points |
|---|---:|
| Correct bucket | 10 |
| Adjacent bucket | 3 |
| Incorrect bucket | 0 |

The system calculates points after six legal deliveries.

Duplicate predictions are prevented using service-level validation and database uniqueness constraints.

Leaderboard rankings are calculated using scored predictions from the current match cycle.

## Real-Time Communication

WebSocket endpoint:

```text
ws://localhost:8080/ws?matchId=demo&since=0
```

Production WebSocket:

```text
wss://krikbuzz-live-n79g.onrender.com/ws?matchId=demo&since=0
```

Supported event types:

- ball
- commentary
- chat
- leaderboard

Each ball contains an increasing sequence number.

When a connection is interrupted, the client reconnects using its last received sequence number.

The server retrieves missed deliveries from PostgreSQL and sends them in order before continuing live delivery.

## AI Integration

### Match Commentary

Commentary processing runs asynchronously.

When enabled, Gemini generates short templates based on delivery outcomes. Templates are cached and populated using actual player names.

Deterministic commentary is available when AI generation is disabled or temporarily unavailable.

The repository defaults to disabled Gemini commentary. Set `GEMINI_COMMENTARY_ENABLED=true` to enable it.

### Ask the Match

The AI assistant answers questions using verified match information retrieved from PostgreSQL.

Example questions:

- What is the current score?
- Who is the top scorer?
- Who is batting now?
- What is the current run rate?
- How many wickets have fallen?
- What is the target?

Gemini classifies supported questions. The backend retrieves the corresponding answer from verified match facts.

Unsupported questions receive a controlled response.

> I cannot answer this using the available match data.

### Chat Moderation

Messages are checked before being stored and broadcast.

The moderation system checks for abusive content, threats, harassment, spam and other inappropriate messages.

| Condition | HTTP status |
|---|---:|
| Message violates guidelines | 422 |
| Rate limit exceeded | 429 |
| Moderation unavailable | 503 |

A user is limited to five chat attempts within ten seconds.

## Testing

### Backend tests

Run from the backend directory with the required environment configured.

```powershell
.\mvnw.cmd test
```

Individual service and security tests:

```powershell
.\mvnw.cmd "-Dtest=AskServiceTest,BallSimulatorTest,ChatServiceTest,PredictionServiceTest,SecurityApiTest" test
```

| Test class | Coverage |
|---|---|
| AskServiceTest | Grounded answers and unsupported questions |
| BallSimulatorTest | Scoring, strike rotation and innings transitions |
| ChatServiceTest | Moderation and rate limiting |
| PredictionServiceTest | Locking, duplicate prevention and scoring |
| SecurityApiTest | JWT authentication and role-based access |
| GeminiModerationIT | Live Gemini moderation integration |
| WebSocketLoadCheck | Concurrent delivery and latency measurement |

### Gemini integration test

Requires a valid Gemini API key and available quota.

```powershell
.\mvnw.cmd "-Dtest=GeminiModerationIT" test
```

### WebSocket load test

Start the local backend first.

From the backend directory, run:

```powershell
java src/test/java/com/krikbuzz/backend/WebSocketLoadCheck.java http://localhost:8080
```

The load test checks:

- 50 concurrent WebSocket clients
- 10 consecutive live deliveries
- 500 expected delivery receipts
- Sequence ordering
- Delivery latency below one second

These are the test acceptance criteria. Actual measurements depend on the deployment environment and network conditions.

### Frontend validation

```bash
npm run lint
npm run build
```

## Deployment

| Component | Platform |
|---|---|
| React frontend | Vercel |
| Spring Boot backend | Render |
| PostgreSQL database | Neon |
| Containerization | Docker |

### Vercel

- Root directory: `frontend`
- Framework: Vite
- Build command: `npm run build`
- Output directory: `dist`
- Environment variable: `VITE_API_BASE_URL`

### Render

- Root directory: `backend`
- Runtime: Docker
- Dockerfile: `./Dockerfile`
- Health check: `/api/health`

Configure the backend environment variables through Render.

The allowed origins must include the deployed frontend origin.

Run only one simulator against the shared database with the current architecture.

## AI Usage Log

AI tools were used during development and as part of the application.

| Tool | Purpose | Validation |
|---|---|---|
| ChatGPT / Codex | Architecture planning, Java and React implementation assistance | Code review and local testing |
| ChatGPT / Codex | Debugging authentication, WebSockets and deployment | Postman requests, logs and browser checks |
| ChatGPT / Codex | Test case preparation and documentation | Compared against the implementation |
| Google Gemini | Cricket question classification | Answers selected from stored match facts |
| Google Gemini | Fan chat moderation | Allowed and blocked message testing |
| Google Gemini | Optional commentary template generation | Outcome-based templates and fallback logic |

## Known Limitations

- The simulator currently operates within a single backend instance.
- Upcoming fixtures are sample data.
- Gemini availability depends on API quota.
- Commentary templates may repeat for similar outcomes.
- Chat rate limiting is stored in application memory.
- Free hosting may introduce cold-start delays.
- Historical ball records continue to accumulate across match cycles.

## Future Improvements

- Redis Pub/Sub for distributed WebSocket broadcasting
- AI-generated innings summaries
- Push notifications for wickets
- Offline scorecard support
- Voice-based match questions
- Automated database retention policies

## Author

**Vijayaboopathi Easwaramoorthi**

India AI Open 2026  
Round 2 — Full Stack Developer (Build)

[GitHub Profile](https://github.com/VijayaboopathiE)