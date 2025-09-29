# Walking Skeleton — Plan (QuestGPT)

> **Notes**
> - Our **full technology stack and setup commands are in `README.md`**. This file is the plan for our end-to-end Walking Skeleton.
> - Our broader **Specification Document** (team, abstract, diagrams, standards) is tracked in `SPECIFICATION.md`. This plan *connects* that spec to a minimal runnable slice.

---

## What is the Walking Skeleton?
A **Walking Skeleton** is the tiniest, working, end-to-end slice of QuestGPT:
**Front end → Back end (API) → Database → Back to Front end**.

It proves our stack is wired correctly. It’s *smaller than an MVP*—the feature can be trivial as long as the full loop works.

---

## Team & Project Context
- **Team:** QuestGPT  
- **Abstract (from `SPECIFICATION.md`):** Infinite survival game with players, enemies, NPCs, and a shop to progress levels. Game ends when the player is defeated.
- **How this plan relates:** The skeleton implements the *simplest possible* round-trip that mimics one turn of the game (issue a command → get a result → persist it).

---

## Skeleton Goal (one tiny feature)
**User story:**  
“As a player, I can enter a simple command (like `look`, `attack`, or `shop`) and see a basic response, while the system records that action in the database.”

**Flow (happy path):**
1. Player opens the web page and sees a single input box + “Send”.
2. Player types a command (e.g., `look`) and clicks “Send”.
3. **Front end** sends `POST /api/command` with `{ sessionId, input }`.
4. **Back end**:
   - Ensures a session exists (creates if missing).
   - Computes a **canned reply** (simple rules below).
   - Writes the action + reply to the **database**.
   - Returns `{ sessionId, reply, turnNumber }`.
5. **Front end** appends the reply to the on-screen transcript.

If that works reliably, the skeleton is complete.

---

## Minimal reply rules (temporary)
For the skeleton only (to avoid real game logic):
- Contains **“look”** → `You are in a small clearing. A path leads north.`
- Contains **“attack”** → `You swing at a training dummy. It wobbles.`
- Contains **“shop”** → `The shopkeeper waves: 'Potions are 5 coins.'`
- Otherwise → `I don’t understand that yet.`

> These rules will later be replaced by real combat/shop systems (or AI text), but they’re enough to validate FE ↔ API ↔ DB.

---

## Planned API (contract)
**Endpoint:** `POST /api/command`  
**Request**
```json
{
  "sessionId": "abc123",   // if missing, backend generates one
  "input": "look"
}

