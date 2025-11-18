# Backend Connectivity - Game Session

## Creating a New Game Session

After calling `POST /api/game/start`:

```javascript
const response = await fetch('http://localhost:8080/api/game/start', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ playerName: 'Hero', buildType: 'Heavy' })
});
const data = await response.json();

// Store token in localStorage
localStorage.setItem('sessionToken', data.sessionToken);
```

## Loading an Existing Game Session

To load the game from a saved token:

```javascript
const token = localStorage.getItem('sessionToken');
if (token) {
  const response = await fetch(`http://localhost:8080/api/game/session/${token}`);
  const sessionView = await response.json();
  // sessionView includes: player stats, inventory, current enemy/shop, messages, etc.
  // Use sessionView to restore complete game state
}
```

The endpoint returns a `SessionView` object with all the information needed to resume:
- Player stats (HP, stamina, coins, level, etc.)
- Current game phase (WELCOME, FIGHT, SHOP, STORY, REWARD, GAME_OVER)
- Inventory items
- Current enemy info (if in combat)
- Current shop info (if in shop)
- Contextual messages to display