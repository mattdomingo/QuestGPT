## What Was Fixed

### 1. **FightService.java**
- Fixed `getCurrentEnemy()` - now queries active enemies from database
- Added missing `Enemy` parameter to `Mappers.toSessionView()` call
- Proper enemy lifecycle management (spawning, tracking, and cleanup)

### 2. **StoreService.java**
- Added missing `Enemy` parameter (null) to `Mappers.toSessionView()` call
- Implemented `buyItem()` method with coin validation and inventory management
- Implemented `sellItem()` method with ownership validation and 50% refund

### 3. **ActionCoordinatorService.java**
- Added natural language parsing to create `FightCommand` and `StoreCommand` objects
- Proper routing from natural language → command objects → services
- Keyword-based action detection with ID extraction

---

## Current System Architecture

```
User Input (Natural Language)
       ↓
ActionCoordinatorService
       ├─ ActionParser (determines intent: FIGHT vs SHOP)
       ├─ parseFightCommand() → FightCommand object
       ├─ parseStoreCommand() → StoreCommand object
       ↓
Service Layer (FightService or StoreService)
       ├─ Executes specific action (ATTACK, BUY, etc.)
       ├─ Updates database (HP, coins, inventory)
       ├─ Generates narrative messages
       ↓
Returns SessionView (updated game state)
```

---

## FightService: Current Implementation

### Available Actions
| Action | Stamina Cost | Current Behavior |
|--------|-------------|------------------|
| **ATTACK** | 10 | Deals player's damage to enemy |
| **DODGE** | 5 | Reduces next enemy attack by 50% |
| **REST** | 0 (gains 20) | Recovers 20 stamina + 5 HP |
| **SWITCH_WEAPON** | 0 | Placeholder (not yet implemented) |

### Current Flow
1. Get or spawn enemy
2. Execute player action (modify player/enemy stats)
3. Enemy takes turn (if alive and has stamina)
4. Check for victory/defeat
5. Record battle if ended
6. Return updated SessionView

### What Works
- Basic combat mechanics
- Stamina management
- Enemy spawning scaled to player level
- Victory rewards (coins, enemy counter, level up)
- Battle event recording

### What Needs Enhancement
- Equipment-based stat bonuses
- LLM-generated battle narratives

---

## StoreService: Current Implementation

### Available Actions
| Action | Purpose | Current Behavior |
|--------|---------|------------------|
| **LIST** | Show items | Displays level-appropriate items from ItemStats |
| **INVENTORY** | Show owned items | Displays player's current inventory |
| **BUY** | Purchase item | Validates coins, creates Item, deducts payment |
| **SELL** | Sell item | Validates ownership, refunds 50%, removes item |
| **DONE** | Exit shop | Transitions to STORY phase |

### Current Flow
1. Get or create ShopEvent (tracks NPC merchant)
2. Execute store action based on command
3. Update coins/inventory as needed
4. Generate messages
5. Return updated SessionView

### What Works
- Basic buy/sell mechanics
- Coin validation
- Inventory management
- Shop event tracking
- Level-based item filtering

### What Needs Enhancement
- Dynamic pricing based on player level/charisma
- LLM-generated items (currently uses ItemStats templates)
- LLM-generated NPC personalities and dialogue

### Files to Reference
- `FightCommand.java` - Available fight actions
- `StoreCommand.java` - Available store actions
- `GameSession.java` - Player state and stats
- `Enemy.java` - Enemy structure
- `ItemStats.java` - Item template structure
- `Item.java` - Owned item instances

### Key Repositories
- `GameSessionRepository` - Player data
- `EnemyRepository` - Active enemies
- `ItemRepository` - Player inventory
- `ItemStatsRepository` - Item templates
- `BattleEventRepository` - Battle history
- `ShopEventRepository` - Shop visit history

### Helpful Utilities
- `Mappers.java` - Convert entities to DTOs
- `ActionParser.java` - Parse natural language intent
- `ActionCoordinatorService` - Route actions to services