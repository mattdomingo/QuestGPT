# User Action Flow (Backend)

```mermaid
sequenceDiagram
    actor Player
    participant Frontend as React Frontend
    participant GameController
    participant ActionCoordinator as Action Service Layer
    participant FightService
    participant StoreService
    participant SessionRepo as GameSessionRepository
    participant EnemyRepo as EnemyRepository
    participant ItemRepo as ItemRepository
    participant BattleRepo as BattleEventRepository
    participant ShopRepo as ShopEventRepository

    Player->>Frontend: Enter natural language command
    Frontend->>GameController: POST /api/game/action (ActionRequest)
    GameController->>ActionCoordinator: parse request, determine intent

    alt Fight Intent
        ActionCoordinator->>FightService: handleFightAction(token, command)
        FightService->>SessionRepo: load GameSession
        FightService->>EnemyRepo: get current enemy or spawn
        FightService->>ItemRepo: load equipped items (if needed)
        FightService->>FightService: process battle mechanics
        FightService->>BattleRepo: record BattleEvent
        FightService->>SessionRepo: update GameSession stats
        FightService-->>ActionCoordinator: SessionView snapshot
    else Store Intent
        ActionCoordinator->>StoreService: handleStoreAction(token, command)
        StoreService->>SessionRepo: load GameSession
        StoreService->>ShopRepo: create or fetch ShopEvent
        StoreService->>ItemStatsRepository: generate store inventory
        StoreService->>ItemRepo: buy/sell items
        StoreService->>SessionRepo: update GameSession coins/inventory
        StoreService-->>ActionCoordinator: SessionView snapshot
    else Other Intent
        ActionCoordinator-->>ActionCoordinator: delegate to future workflows
    end

    ActionCoordinator-->>GameController: SessionView
    GameController-->>Frontend: 200 OK + SessionView JSON
    Frontend-->>Player: Updated UI (stats, inventory, narrative)
```