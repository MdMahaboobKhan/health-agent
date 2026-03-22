# VITA — Personal Health Agent

A mobile-friendly AI health assistant that helps you track meals, workouts, supplements, and health metrics. Powered by Claude (Anthropic).

---

## Tech Stack

| Layer | Technology | Purpose |
|---|---|---|
| Frontend | HTML / CSS / Vanilla JS | Mobile-first chat UI |
| Backend | Java 21 + Spring Boot 3 | Secure API proxy, context building |
| AI | Claude (claude-sonnet-4) | Vision, reasoning, nutrition analysis |
| Storage (Phase 1) | localStorage | Zero-setup local persistence |
| Storage (Phase 2) | Supabase (PostgreSQL) | Cloud sync across devices |
| Backend hosting | Railway | Free tier, auto-deploys from GitHub |
| Frontend hosting | GitHub Pages | Free static hosting |

---

## Project Structure

```
vita-health-agent/
├── frontend/
│   ├── index.html      # App shell
│   ├── style.css       # All styling
│   ├── app.js          # UI logic and event handling
│   ├── api.js          # Calls the Spring Boot backend
│   └── db.js           # Storage abstraction (localStorage → Supabase)
│
├── backend/
│   └── src/main/java/com/vita/
│       ├── VitaApplication.java          # Entry point
│       ├── controller/
│       │   ├── HealthController.java     # GET /api/v1/health
│       │   ├── ChatController.java       # POST /api/v1/chat
│       │   └── LogController.java        # CRUD /api/v1/logs
│       ├── service/
│       │   ├── ClaudeService.java        # Anthropic API calls
│       │   ├── ContextService.java       # Builds Claude system prompt
│       │   └── LogService.java           # Log business logic
│       ├── model/
│       │   ├── ChatRequest.java
│       │   ├── ChatResponse.java
│       │   ├── ConversationMessage.java
│       │   ├── LogEntry.java
│       │   └── ParsedLogData.java
│       └── config/
│           └── CorsConfig.java           # CORS for frontend ↔ backend
│
├── .env.example        # Template — copy to .env and fill in keys
├── .gitignore          # Keeps .env and build artifacts off GitHub
├── AGENTS.md           # Instructions for AI coding assistants
└── README.md           # This file
```

---

## Getting Started

### Prerequisites
- Java 21
- Maven 3.8+
- An Anthropic API key ([console.anthropic.com](https://console.anthropic.com))

### 1. Clone the repo

```bash
git clone https://github.com/YOUR_USERNAME/vita-health-agent.git
cd vita-health-agent
```

### 2. Set up environment variables

```bash
cp .env.example .env
```

Edit `.env` and add your Anthropic API key:
```
ANTHROPIC_API_KEY=sk-ant-your-key-here
```

### 3. Run the backend

```bash
cd backend
mvn spring-boot:run
```

Backend starts at `http://localhost:8080`  
Test it: `http://localhost:8080/api/v1/health`

### 4. Open the frontend

Open `frontend/index.html` in your browser directly, or use a simple local server:

```bash
cd frontend
npx serve .
# or: python3 -m http.server 3000
```

---

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/v1/health` | Liveness check |
| `POST` | `/api/v1/chat` | Send a message, get AI response |
| `GET` | `/api/v1/logs/today` | Get today's log entries |
| `GET` | `/api/v1/logs/summary?days=7` | Get daily summaries |
| `POST` | `/api/v1/logs` | Save a log entry |
| `DELETE` | `/api/v1/logs/{id}` | Delete a log entry |

---

## Memory & Cost Management

Every chat request includes a system prompt with:
- Your health profile (static, ~150 tokens)
- Past 7-day summaries (compact, ~200 tokens)
- Today's full logs (~300 tokens)
- Last 10 conversation messages (~600 tokens)

**Hard cap: ~1,400 tokens per request ≈ $0.002**  
100 messages/day ≈ $0.20/day

---

## Deployment

### Backend → Railway

1. Push to GitHub
2. Create a new project at [railway.app](https://railway.app)
3. Connect your GitHub repo → select `backend/` directory
4. Add environment variables in Railway dashboard (copy from `.env`)
5. Railway auto-deploys on every `git push`

### Frontend → GitHub Pages

1. Go to your GitHub repo → Settings → Pages
2. Source: `Deploy from a branch`
3. Branch: `main`, folder: `/frontend`
4. Update `BACKEND_URL` in `frontend/api.js` with your Railway URL

---

## Roadmap

- [x] Phase 1 — Core chat + local storage
- [ ] Phase 2 — Supabase integration (cloud sync)
- [ ] Phase 3 — Weekly insights and trends
- [ ] Phase 4 — Cholesterol-aware meal scoring

---

## Health Profile

This app is pre-configured with the following health context (editable in `ContextService.java`):

- LDL: 173 mg/dL (target < 100)
- HDL: 45 mg/dL
- Daily protein goal: 130–150g
- Dietary focus: reduce saturated fat, limit egg yolks
