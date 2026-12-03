# AI Investor Pitch Arena

Spring Boot 3 (Java 21) backend + React/TypeScript/Tailwind frontend.

## Run

Backend (needs Java 21 and Maven):

    cd backend
    mvn spring-boot:run

Runs on http://localhost:8080 (H2 console: /h2-console, JDBC URL jdbc:h2:mem:arena).
Without an LLM key it uses a deterministic fallback so the demo never crashes.
For real AI investors, set the key first (the call is written for the Anthropic API):

    export LLM_API_KEY=your-key        # PowerShell: $env:LLM_API_KEY="your-key"

Frontend (needs Node 18+):

    cd frontend
    npm install
    npm run dev

Open http://localhost:5173 (Vite proxies /api to port 8080).
To use a second device, open http://<your-ip>:5173 and join the session by number.

## Ownership (zero file overlap)

| Member | Folder |
|---|---|
| Shared | backend/pom.xml, application.yml, ArenaApplication, common/, frontend/src/types, src/api, App.tsx |
| 1A | backend/.../finance/ |
| 1B | backend/.../ai/ |
| 2A | frontend/src/components/stage/ |
| 2B | frontend/src/components/deal/ |

## API

- POST /api/pitches (PDF multipart "file", or JSON), PUT/GET /api/pitches/{id}
- GET /api/pitches/{id}/stream (SSE events: snapshot, turn, offer, status, vote, end)
- POST /api/pitches/{id}/reply, /next-turn, /vote, /end
- GET/POST /api/pitches/{id}/offers, POST /api/offers/{id}/counter, /accept
- GET /api/pitches/{id}/scorecard
