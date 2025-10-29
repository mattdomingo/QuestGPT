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
  const gameData = await fetch(`http://localhost:8080/api/game/session/${token}`);
  const session = await gameData.json();
  // Use session data to restore game state
}
```