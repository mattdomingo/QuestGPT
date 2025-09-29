# Walking Skeleton Plan — QuestGPT

> **What this is:** A minimal, end-to-end plan to prove we can wire up **frontend → backend → database → backend → frontend**.
>
> **Where the tech stack lives:** Full technology choices and how to run each piece are documented in **`README.md`**. This file focuses on the *plan* and acceptance criteria for the Walking Skeleton.

---

## 1) Goal (What we must demonstrate)

- A user types a command in the **frontend** (e.g., “look”, “attack goblin”).
- The command is sent to the **backend**.
- The backend **persists** the interaction in the **database**.
- The backend returns a **reply** (simple canned logic is fine).
- The **frontend** renders the reply and keeps the ongoing transcript.
- This loop repeats, proving integration across all three layers.

This skeleton is **not** an MVP; it’s a minimal vertical slice that proves integrations and deploy/run basics.

---

## 2) Scope (What’s in / out)

**In:**
- One page UI: input box, send button, transcript panel, reset-session button.
- One backend endpoint to handle commands.
- A tiny schema (sessions + moves) and real DB insert/select.
- Simple canned game logic (no AI required for the skeleton).
- Basic error handling and CORS.

**Out (for now):**
- Full combat systems, inventory, AI/LLM, real auth, complex state machines.
- Pretty UI/animations.
- Complex migrations or production hardening.

---

## 3) End-to-End Flow (Happy path)

```mermaid
sequenceDiagram
    participant FE as Frontend (Browser)
    participant BE as Backend (Service)
    participant DB as Database

    FE->>BE: POST /api/command {sessionId?, input}
    BE->>DB: upsert/select session
    BE->>DB: INSERT moves (sessionId, turnNumber, input, reply)
    DB-->>BE: OK + move row
    BE-->>FE: 200 {sessionId, reply, turnNumber, timestamp}
    FE->>FE: Render reply & persist sessionId (localStorage)

