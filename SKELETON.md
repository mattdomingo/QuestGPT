# Walking Skeleton — Plan (QuestGPT)

> **What this is:** A simple, concrete plan for our **end-to-end Walking Skeleton**.  
> **Where to find stack/setup commands:** See `README.md` (we’ll keep all tech-stack details and run commands there).  
> This file focuses on **what** we’ll build for the skeleton and **how** we’ll prove the full loop works.

---

## Goal (one tiny feature, full loop)
We will implement the **smallest possible, working slice** of the game:

**Front end → Back end (API) → Database → Back to Front end**

**User story:**  
“As a player, I can type a simple command (e.g., `look`, `attack`, `shop`) and get a text reply. That command and reply are saved to the database so the turn count increases each time.”

If that works, the skeleton is *done*. It doesn’t need real game logic yet.

---

## Small, fixed rules (temporary)
For the skeleton (just to prove the pipeline), the backend replies with canned text:
- Input contains **“look”** → `You are in a small clearing. A path leads north.`
- Input contains **“attack”** → `You swing at a training dummy. It wobbles.`
- Input contains **“shop”** → `The shopkeeper waves: 'Potions are 5 coins.'`
- Otherwise → `I don’t understand that yet.`

Later we’ll replace these with real combat/shop systems (or AI text).

---

## API (contract)
**Endpoint:** `POST /api/command`

**Request**
```json
{
  "sessionId": "abc123",   // optional: if missing, backend generates one
  "input": "look"
}

