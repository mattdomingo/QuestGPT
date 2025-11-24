---
title: QuestGPT Database Schema
---

# QuestGPT Database Entity Relationship Diagram

## Current Schema

```mermaid
erDiagram
    GameSession ||--o{ BattleEvent : "has"
    GameSession ||--o{ ShopEvent : "visits"
    GameSession ||--o{ Enemy : "spawns"
    BattleEvent }o--|| Enemy : "fought"
    ShopEvent ||--o{ ShopPurchasedSlot : "tracks bought slots"

    GameSession {
        int id PK "Auto-increment primary key"
        string session_token UK "Unique 64-char token"
        boolean is_active "Session active flag"
        string player_name "Player display name"
        enum build_type "HEAVY, LIGHT, or BALANCED"
        int current_hp "Current hit points"
        int max_hp "Maximum hit points"
        int damage "Attack damage"
        int speed "Movement/action speed"
        int current_stamina "Current stamina points"
        int max_stamina "Maximum stamina points"
        int coins "In-game currency"
        int weapon_level "Current weapon upgrade level"
        int armor_level "Current armor upgrade level"
        int gem_level "Current gem upgrade level"
        enum current_phase "Game phase state"
        int level "Current level/stage"
        int enemies_defeated "Total enemies killed"
        datetime created_at "Session creation time"
        datetime last_active_at "Last activity timestamp"
        datetime expires_at "Session expiration time"
    }

    Enemy {
        long id PK "Auto-increment primary key"
        int session_id FK "References GameSession"
        string name "Enemy name"
        int hp "Enemy hit points"
        int stamina "Enemy stamina points"
        int damage "Enemy attack damage"
        int speed "Enemy action speed"
        int coins "Coins rewarded on defeat"
    }

    BattleEvent {
        long id PK
        int session_id FK "References GameSession"
        long enemy_id FK "References Enemy"
        int damage_dealt "Damage player dealt"
        int damage_taken "Damage player received"
        boolean victory "Battle outcome"
        int coins_earned "Coins from battle"
        datetime battle_time "When battle occurred"
    }

    ShopEvent {
        long id PK
        int session_id FK "References GameSession"
        string npc_name "Randomly selected from predefined list"
        string npc_description "LLM-generated full NPC description"
        string shop_type "Shop category"
        int coins_spent "Total spent in visit"
        datetime visit_time "When shop was visited"
    }

    ShopPurchasedSlot {
        long shop_event_id FK "References ShopEvent"
        int slot_index "Inventory slot number purchased"
    }
```
