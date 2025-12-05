import React, { useState, useEffect } from 'react';
import GameSidebar from './components/sidebar/GameSidebar';
import StoryPanel from './components/story/StoryPanel';
import TipsPanel from './components/TipsPanel';
import gameApi from './services/api';
import './GameScreen.css';

const saveMessageHistory = (messages, sessionToken) => {
  try {
    const MAX_MESSAGES = 200;
    const truncated = messages.slice(-MAX_MESSAGES);
    localStorage.setItem(`messageHistory_${sessionToken}`, JSON.stringify(truncated));
  } catch (e) {
    console.warn('Could not save message history:', e);
  }
};

const loadMessageHistory = (sessionToken) => {
  try {
    const stored = localStorage.getItem(`messageHistory_${sessionToken}`);
    return stored ? JSON.parse(stored) : [];
  } catch (e) {
    return [];
  }
};

const clearMessageHistory = (sessionToken) => {
  try {
    localStorage.removeItem(`messageHistory_${sessionToken}`);
  } catch (e) {
    // Ignore
  }
};

const determineMessageType = (text) => {
  if (text.toLowerCase().startsWith('error')) return 'error';
  return 'system';
};

// Helper functions
const getTipsForPhase = (phase) => {
  const tipsByPhase = {
    WELCOME: [
      'Choose your build wisely - it affects your entire journey',
      'Heavy builds are great for beginners',
      'Click around the left panel to explore your stats!',
      'Type "shop" to visit a merchant',
      'Type "fight" to battle enemies',
    ],
    SHOP: [
      'Buy items to increase your stats',
      'Armor items will make you live longer',
      'Buy a weapon to do more damage to enemies',
      'Items scale with your level',
      'Type "done" to leave the shop'
    ],
    FIGHT: [
      'ATTACK - costs 10 stamina, always hits',
      'DODGE left/right - costs 10 stamina; heals ~10% max HP (min 15) on success; fail takes 50% dmg',
      'REST - recover ~25% max stamina (min 30); enemy attacks if they have stamina',
      'Watch enemy stamina: they must rest when low; rest safely if they are drained',
      'You lose if HP hits 0; keep stamina to avoid being forced to rest'
    ],
    REWARD: [
      'Great win!',
      'Spend the gold you got at shops to increase your power',
      'Type "shop" to visit a merchant',
      'Type "fight" to battle enemies',
    ],
    STORY: [
      'Explore your options carefully, there are dangerous monsters around every corner',
      'Make sure to heal up before you do battle',
      'Type "shop" to visit a merchant',
      'Type "fight" to battle enemies',
    ],
    GAME_OVER: [
      'Better luck next time!',
      'Try an easier build next time; balanced and heavy are great for beginners',
    ]
  };
  return tipsByPhase[phase];
};

const getRankFromLevel = (level) => {
  if (level <= 3) return 'Novice';
  if (level <= 6) return 'Apprentice';
  if (level <= 10) return 'Knight';
  if (level <= 15) return 'Champion';
  return 'Legend';
};

const calculateLevelProgress = (enemiesDefeated) => {
  const enemiesPerLevel = 3;
  return ((enemiesDefeated % enemiesPerLevel) / enemiesPerLevel) * 100;
};

const getPromptForPhase = (phase) => {
  const prompts = {
    WELCOME: 'What do you do?',
    SHOP: 'Enter: buy [item] or done',
    FIGHT: 'Enter: attack, dodge [left/right], rest',
    STORY: 'What do you do next?',
    GAME_OVER: 'Game Over'
  };
  return prompts[phase] || 'Enter command';
};

export default function GameScreen() {
  const [sessionToken, setSessionToken] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [showVictory, setShowVictory] = useState(false);
  const [pendingName, setPendingName] = useState(null); // For multi-step initialization
  const [messageHistory, setMessageHistory] = useState([
    {
      id: 'welcome-0',
      text: `Welcome to QuestGPT!

To begin your adventure, please tell me your name.

Example: "My name is Hero" or just "Hero"`,
      phase: 'WELCOME',
      type: 'system',
      isUser: false
    }
  ]);
  
  const buildInitialState = () => ({
    player: {
      rank: 'Novice',
      level: 1,
      levelProgress: 0,
      hp: 80,
      maxHp: 100,
      stamina: 75,
      maxStamina: 100,
      coins: 0,
      enemiesDefeated: 0
    },
    inventory: [],
    stats: {
      maxHp: 100,
      damage: 10,
      speed: 10
    },
    story: {
      text: `Welcome to QuestGPT!

To begin your adventure, please tell me your name.

Example: "My name is Hero" or just "Hero"`,
      prompt: 'Enter your name',
      npcDescription: null,
      storeItems: []
    },
    phase: 'WELCOME',
    tips: getTipsForPhase('WELCOME')
  });

  const [gameState, setGameState] = useState(buildInitialState());

  // Initialize game session from backend
  useEffect(() => {
    // Check if there's a stored session token
    const storedToken = localStorage.getItem('gameSessionToken');
    if (storedToken) {
      loadSession(storedToken);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const loadSession = async (token) => {
    setLoading(true);
    setError(null);
    try {
      const sessionView = await gameApi.getSession(token);
      // Backend now returns SessionView with all game context
      updateGameStateFromSessionView(sessionView);
      setSessionToken(token);
      localStorage.setItem('gameSessionToken', token);

      // Load message history from localStorage
      const savedMessages = loadMessageHistory(token);
      if (savedMessages && savedMessages.length > 0) {
        setMessageHistory(savedMessages);
      }
    } catch (err) {
      console.error('Failed to load session:', err);
      setError('Session expired or invalid. Please start a new game.');
      localStorage.removeItem('gameSessionToken');
    } finally {
      setLoading(false);
    }
  };

  const updateGameStateFromSession = (session) => {
    setGameState(prev => ({
      ...prev,
      player: {
        rank: getRankFromLevel(session.level),
        level: session.level,
        levelProgress: calculateLevelProgress(session.enemiesDefeated),
        hp: session.currentHp,
        maxHp: session.maxHp,
        stamina: session.currentStamina,
        maxStamina: session.maxStamina,
        coins: session.coins,
        enemiesDefeated: session.enemiesDefeated
      },
      stats: {
        maxHp: session.maxHp,
        damage: session.damage,
        speed: session.speed
      },
      inventory: session.inventory || [],
      story: {
        text: session.messages?.join('\n\n') || 'Continue your adventure...',
        prompt: getPromptForPhase(session.currentPhase),
        npcDescription: session.npcDescription || null,
        storeItems: session.storeItems || []
      },
      phase: session.currentPhase,
      tips: getTipsForPhase(session.currentPhase)
    }));
  };

  const updateGameStateFromSessionView = (sessionView) => {
    // Add new messages to history
    if (sessionView.messages && sessionView.messages.length > 0) {
      const newMessages = sessionView.messages.map((text, idx) => ({
        id: `${Date.now()}-${idx}`,
        text,
        phase: sessionView.phase,
        type: determineMessageType(text),
        isUser: false
      }));

      setMessageHistory(prev => {
        const updated = [...prev, ...newMessages];
        if (sessionToken) {
          saveMessageHistory(updated, sessionToken);
        }
        return updated;
      });
    }

    // Detect transition to REWARD phase (victory)
    const wasInFight = gameState.phase === 'FIGHT';
    const isNowReward = sessionView.phase === 'REWARD';
    
    if (wasInFight && isNowReward) {
      setShowVictory(true);
      // Auto-reset after banner shows
      setTimeout(() => setShowVictory(false), 3100);
    }
    
    setGameState(prev => ({
      ...prev,
      player: {
        rank: getRankFromLevel(sessionView.level),
        level: sessionView.level,
        levelProgress: calculateLevelProgress(sessionView.enemiesDefeated ?? 0),
        hp: sessionView.currentHp,
        maxHp: sessionView.maxHp,
        stamina: sessionView.currentStamina,
        maxStamina: sessionView.maxStamina,
        coins: sessionView.coins,
        enemiesDefeated: sessionView.enemiesDefeated ?? 0
      },
      stats: {
        maxHp: sessionView.maxHp,
        damage: sessionView.damage,
        speed: sessionView.speed
      },
      inventory: Array.isArray(sessionView.inventory) ? sessionView.inventory : [],
      story: {
        prompt: getPromptForPhase(sessionView.phase),
        npcDescription: sessionView.npcDescription || null,
        storeItems: sessionView.storeItems || []
      },
      phase: sessionView.phase,
      tips: getTipsForPhase(sessionView.phase)
    }));
  };

  const handleCommand = async (command) => {
    if (!command.trim()) return;

    // Add user command to message history
    const userMessage = {
      id: `${Date.now()}-user`,
      text: command,
      phase: gameState.phase,
      type: 'user',
      isUser: true
    };

    setMessageHistory(prev => {
      const updated = [...prev, userMessage];
      if (sessionToken) {
        saveMessageHistory(updated, sessionToken);
      }
      return updated;
    });

    setLoading(true);
    setError(null);

    try {
      if (!sessionToken) {
        // Multi-step initialization: pass pendingName if we have one
        const response = await gameApi.startGameNatural(command, pendingName);
        
        if (response.errorMessage && !response.parsedName) {
          // True error - show it
          setError(response.errorMessage);
        } else if (response.parsedName && !response.gameData) {
          // Step 1 complete: name captured, need build type
          setPendingName(response.parsedName);
          
          // Add system message asking for build type
          const buildMessage = {
            id: `${Date.now()}-system`,
            text: response.message,
            phase: 'WELCOME',
            type: 'system',
            isUser: false
          };
          setMessageHistory(prev => [...prev, buildMessage]);
        } else if (response.gameData) {
          // Session created successfully
          const token = response.gameData.sessionToken;
          setSessionToken(token);
          setPendingName(null);
          localStorage.setItem('gameSessionToken', token);
          await loadSession(token);
        } else if (response.message) {
          // Some other message from backend
          setError(response.message);
        }
      } else {
        const actionResp = await gameApi.submitAction(sessionToken, command);
        if (actionResp.errorMessage) {
          setError(actionResp.errorMessage);
        }
        const view = actionResp.sessionView || (actionResp.sessionToken ? actionResp : null);
        if (view) {
          updateGameStateFromSessionView(view);
        }
      }
    } catch (err) {
      console.error('Command failed:', err);
      setError(err.message || 'Failed to process command');
    } finally {
      setLoading(false);
    }
  };

  const handleNewGame = async () => {
    if (loading) return; // prevent reset mid-request
    
    const tokenToDelete = sessionToken || localStorage.getItem('gameSessionToken');
    
    // Delete session from database if one exists
    if (tokenToDelete) {
      // Clear message history for this session
      clearMessageHistory(tokenToDelete);
      
      // Delete session and associated data from backend
      await gameApi.deleteSession(tokenToDelete);
    }
    
    // Clear local storage
    localStorage.removeItem('gameSessionToken');
    
    // Force hard refresh to reset all state
    window.location.reload();
  };

  if (loading && !sessionToken) {
    return (
      <div className="game-screen">
        <div className="loading-screen">Loading game...</div>
      </div>
    );
  }

  return (
    <div className="game-screen">
      <GameSidebar 
        playerData={gameState.player}
        inventory={gameState.inventory}
        stats={gameState.stats}
      />
      <StoryPanel
        messages={messageHistory}
        npcDescription={gameState.story.npcDescription}
        storeItems={gameState.story.storeItems}
        prompt={gameState.story.prompt}
        onCommand={handleCommand}
        loading={loading}
        error={error}
        phase={gameState.phase}
        showVictory={showVictory}
      />
      <TipsPanel tips={gameState.tips} phase={gameState.phase} />
      <button
        type="button"
        className="new-game-btn"
        onClick={handleNewGame}
        disabled={loading}
        aria-label="Start a new game"
      >
        New Game
      </button>
    </div>
  );
}
