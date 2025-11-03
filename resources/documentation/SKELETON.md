# Walking Skeleton Plan — QuestGPT

> The full technology stack and tooling notes live in the **README**.  
> This file only defines the **minimum vertical slice** to prove front end ⇄ back end ⇄ database wiring.

---

## 1) Goal (Super Simple)

Ship a tiny end-to-end slice:

- A **single button** in the frontend.
- Clicking it sends a **POST** to the backend with a small JSON `{ message: "..." }`.
- The **Spring Boot** backend writes that message to the database and returns a confirmation.
- The frontend shows the confirmation (id + timestamp).

No auth, no game logic, no styling required.

---

## 2) Flow

```mermaid
flowchart LR
  FE[Frontend (localhost:3000)\n'Send Signal' Button]
  -->|POST /api/signal| BE[(Spring Boot API\nlocalhost:8080)]
  BE -->|INSERT| DB[(MySQL)]
  DB -->|Row saved| BE
  BE -->|JSON Response| FE

