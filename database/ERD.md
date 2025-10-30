---
title: QuestGPT Database Schema
---

# QuestGPT Database Entity Relationship Diagram

## Current Schema

```mermaid
erDiagram
    GameSession ||--o{ BattleEvent : "has"
    GameSession ||--o{ ShopEvent : "visits"
    GameSession ||--o{ Item : "owns"
    GameSession ||--o{ Enemy : "spawns"
    BattleEvent }o--|| Enemy : "fought"
    ShopEvent ||--o{ Item : "sold"
    ItemStats ||--o{ Item : "instance of"

    GameSession {
        int id PK "Auto-increment primary key"
        string session_token UK "Unique 256-bit token"
        boolean is_active "Session active flag"
        string player_name "Player display name"
        enum build_type "Heavy, Light, or Balanced"
        int current_hp "Current hit points"
        int max_hp "Maximum hit points"
        int current_stamina "Current stamina points"
        int max_stamina "Maximum stamina points"
        int damage "Attack damage"
        int speed "Movement/action speed"
        int coins "In-game currency"
        enum current_phase "Game phase state"
        int level "Current level/stage"
        int enemies_defeated "Total enemies killed"
        datetime created_at "Session creation time"
        datetime last_active_at "Last activity timestamp"
        datetime expires_at "Session expiration time"
    }

    Enemy {
        int id PK "Auto-increment primary key"
        int session_id FK "References GameSession"
        string name "Enemy name"
        int hp "Enemy hit points"
        int stamina "Enemy stamina points"
        int damage "Enemy attack damage"
        int speed "Enemy action speed"
        int coins "Coins rewarded on defeat"
    }

    BattleEvent {
        int id PK
        int session_id FK "References GameSession"
        int enemy_id FK "References Enemy (instance data)"
        int damage_dealt "Damage player dealt"
        int damage_taken "Damage player received"
        boolean victory "Battle outcome"
        int coins_earned "Coins from battle"
        datetime battle_time "When battle occurred"
    }

    ShopEvent {
        int id PK
        int session_id FK "References GameSession"
        string npc_name "LLM-generated name"
        string npc_description "LLM backstory"
        string npc_appearance "LLM visual description"
        string npc_personality "LLM personality traits"
        string shop_type "Weapons, Armor, General, etc"
        int coins_spent "Total spent in visit"
        datetime visit_time "When shop was visited"
    }

    Item {
        int id PK
        int session_id FK "References GameSession"
        int item_stats_id FK "References ItemStats template"
        int shop_event_id FK "Where purchased (nullable)"
        int price_paid "Actual price paid (can vary)"
        boolean equipped "Currently equipped flag"
        datetime acquired_at "When item was obtained"
    }

    ItemStats {
        int id PK
        string item_name "LLM-generated name"
        string item_type "Weapon, Armor, Consumable"
        string description "LLM-generated description"
        int damage_bonus "Attack bonus"
        int defense_bonus "Defense bonus"
        int speed_bonus "Speed bonus"
        int hp_bonus "Health bonus"
        int base_cost "Base purchase price"
        int level_generated "Player level when generated"
        datetime generated_at "When LLM created this"
    }
```
