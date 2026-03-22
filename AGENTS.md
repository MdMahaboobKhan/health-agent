# AGENTS.md — Instructions for AI Coding Assistants

This file tells AI tools (Claude, Cursor, GitHub Copilot, etc.) how this project
is structured so they give accurate, consistent help without needing re-explanation.

---

## Project Overview

VITA is a personal health agent — a mobile-first web app with a Java/Spring Boot
backend and vanilla JS frontend. The AI layer is Claude (Anthropic). The user
tracks meals, workouts, supplements, and health metrics through a chat interface.

---

## Architecture

```
Frontend (GitHub Pages)  →  Backend (Spring Boot / Railway)  →  Claude API
HTML / CSS / JS              Java 21, Maven, port 8080           Anthropic
     ↕                              ↕
localStorage (Phase 1)       Supabase PostgreSQL (Phase 2)
```

---

## Backend — Spring Boot

**Language:** Java 21  
**Framework:** Spring Boot 3.2.x  
**Build tool:** Maven (`backend/pom.xml`)  
**Entry point:** `backend/src/main/java/com/vita/VitaApplication.java`  
**Config:** `backend/src/main/resources/application.properties`  
**Secrets:** `.env` file (never committed), loaded by `spring-dotenv`

### Layer Responsibilities

| Layer | Package | Rule |
|---|---|---|
| Controller | `com.vita.controller` | HTTP in/out ONLY. No business logic. |
| Service | `com.vita.service` | All business logic lives here. |
| Repository | `com.vita.repository` | All database access. Phase 2. |
| Model | `com.vita.model` | Data shapes. Lombok annotations. |
| Config | `com.vita.config` | Spring configuration beans. |

### Key Services

- `ClaudeService.java` — **only file** that calls the Anthropic API. Uses `RestTemplate`.
- `ContextService.java` — builds the Claude system prompt. Token cap enforced here.
- `LogService.java` — business logic for log entries. Phase 1: in-memory. Phase 2: database.

### API Convention

All endpoints are prefixed `/api/v1/`.  
Use REST conventions: nouns not verbs, HTTP method expresses action.  
Return `ResponseEntity<T>` from all controllers.

### Dependency Injection

Always use constructor injection (`@RequiredArgsConstructor` + `final` fields).  
Never use `@Autowired` on fields directly.

### Lombok

All model classes use `@Data @Builder @NoArgsConstructor @AllArgsConstructor`.  
Services use `@Slf4j` for logging and `@RequiredArgsConstructor` for injection.

---

## Frontend — Vanilla JS

**Hosting:** GitHub Pages, serves the `frontend/` folder  
**No framework** — plain HTML, CSS, JavaScript

### File Responsibilities

| File | Responsibility |
|---|---|
| `index.html` | App shell. No inline JS. |
| `style.css` | All styles. CSS variables in `:root`. |
| `app.js` | UI logic only. No fetch(). No localStorage. |
| `api.js` | All `fetch()` calls to backend. One source of truth for backend URL. |
| `db.js` | All `localStorage` access. Abstraction layer — swappable with Supabase. |

### Critical Rules

- `app.js` never calls `fetch()` — always delegates to `api.js`
- `app.js` never calls `localStorage` — always delegates to `db.js`
- `api.js` never calls `localStorage` — always delegates to `db.js`
- Backend URL lives only in `api.js` — change it in one place

---

## Memory / Context System

The system prompt sent to Claude on every request has a hard token cap of **1,400 tokens**.

Layers (in `ContextService.java`):
1. Identity (~100 tokens) — static
2. Health profile (~150 tokens) — static, from user profile
3. Past 7 days (~200 tokens) — compact daily summaries
4. Today's logs (~300 tokens) — full detail
5. Conversation history — last 10 messages, managed by frontend `db.js`

If system prompt exceeds cap, layer 3 (past days) is dropped first.

---

## Health Profile (Context)

Pre-loaded in `ContextService.java`:
- LDL: 173 mg/dL (target < 100) — HIGH PRIORITY
- HDL: 45 mg/dL
- Protein goal: 130–150g/day
- Max 1 egg yolk per 2–3 days
- Preferred proteins: chicken, fish, whey isolate, Greek yogurt

---

## Environment Variables

| Variable | Used in | Notes |
|---|---|---|
| `ANTHROPIC_API_KEY` | `ClaudeService.java` | Never log or expose |
| `SUPABASE_DB_URL` | `application.properties` | Phase 2 only |
| `SUPABASE_DB_USER` | `application.properties` | Phase 2 only |
| `SUPABASE_DB_PASSWORD` | `application.properties` | Phase 2 only |

---

## What NOT to Do

- Never put API keys in any Java file or JS file
- Never put business logic in controllers
- Never call `localStorage` from `app.js` — use `db.js`
- Never call `fetch()` from `app.js` — use `api.js`
- Never call Anthropic API from the frontend — always through backend
- Never log health data to the console or application logs
- Never change the `db.js` interface without updating both Phase 1 and Phase 2 implementations

---

## Phase Tracker

| Feature | Status |
|---|---|
| Spring Boot skeleton | ✅ Done |
| Claude API integration | ✅ Done (ClaudeService) |
| Frontend chat UI | ✅ Done |
| localStorage layer | ✅ Done (db.js) |
| Supabase integration | ⬜ Phase 2 |
| Profile editing UI | ⬜ Phase 2 |
| Weekly trends / insights | ⬜ Phase 3 |
| Railway deployment | ⬜ Phase 3 |
