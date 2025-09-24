# Walking Skeleton — Plan

> **Note:** Our specific technology stack and setup commands are documented in **README.md**.  
> This file focuses on the *plan* and *flow* for the Walking Skeleton (the tiniest end-to-end slice of our app).

---

## What is the Walking Skeleton?
A **Walking Skeleton** is a minimal proof that our three layers can communicate end-to-end:
**Front end → Back end (API) → Database → Back to Front end**.  
It’s smaller than an MVP; it’s not “useful,” it just proves the pipes are connected.

---

## Goal for this skeleton
- A player enters a simple command (e.g., `look`) in the **front end**.
- The **front end** sends the command to our **API**.
- The **API** stores the command and a canned reply in the **database**.
- The **API** returns the reply (and a turn number) to the **front end**, which displays it.

If this round trip works reliably, the skeleton is complete.

---

## Minimal user flow
1. User opens the page and sees a textbox + “Send”.
2. User types a command (e.g., `look`) and submits.
3. Front end `POST`s to `/api/command` with `{ sessionId, input }`.
4. API:
   - Ensures the session exists (creates if missing).
   - Computes a **simple canned reply** (rules below).
   - Inserts `{ sessionId, input, reply }` into the DB.
   - Returns `{ sessionId, reply, turnNumber }`.
5. Front end appends the reply to the conversation list.

---

## Tiny reply rules (for the skeleton only)
- Contains **“look”** → `You are in a small room. There is a door to the north.`
- Contains **“north”** → `The door is locked.`
- Otherwise → `I don’t understand that yet.`

> Later we can replace this with real game logic or LLM-generated text.

---
