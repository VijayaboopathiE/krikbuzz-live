
# Krikbuzz Live

An AI-powered real-time cricket match centre developed for the India AI Open Round 2 — Full Stack Developer (Build).

## Objective

Build a responsive cricket platform that provides real-time match updates, AI-powered commentary, predictions, leaderboards and fan interactions.

## Planned Features

- User authentication and role-based authorization
- Live cricket scoreboard
- Automated ball-by-ball simulation
- Real-time updates using WebSockets
- Reconnection and missed-ball recovery
- Over-based predictions and leaderboard
- Real-time fan chat with AI moderation
- AI-generated cricket commentary
- Match-based AI question answering

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | React |
| Backend | Java, Spring Boot |
| Database | PostgreSQL |
| Security | Spring Security, JWT |
| Real-time | WebSocket |
| AI | Gemini API (proposed) |
| Testing | JUnit, Mockito, Postman, k6 |
| Version Control | Git, GitHub |


##System Architecture
flowchart TD
    U[User] --> F[React Frontend]
    F <-->|REST API| B[Spring Boot]
    F <-->|WebSocket| B
    B <--> D[(PostgreSQL)]
    S[Ball Simulator] --> B
    B <--> A[AI Service]


## Project Status

Under active development.

## Developer

Vijayaboopathi Easwaramoorthi

## Competition

India AI Open 2026 — Round 2

Track: Full Stack Developer (Build)

Submission deadline: 27 December 2026, 11:59 PM IST.
