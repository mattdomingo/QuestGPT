import React, { useState, useEffect } from 'react';
import GameSidebar from './components/sidebar/GameSidebar';
import StoryPanel from './components/story/StoryPanel';
import TipsPanel from './components/TipsPanel';
import gameApi from './services/api';
import './GameScreen.css';

export default function GameScreen() {
  const [sessionToken, setSessionToken] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  
  const [gameState, setGameState] = useState({
    player: {
      rank: 'Novice',
      level: 1,
      levelProgress: 0,
      hp: 80,
      maxHp: 100,
      stamina: 75,
      maxStamina: 100,
      coins: 0
    },
    inventory: [],
    stats: {
      maxHp: 100,
      damage: 10,
      speed: 10
    },
    story: {
      text: `Welcome to QuestGPT!

To begin your adventure, tell me your name and what type of character you want to be:
• Heavy: High HP, High Damage, Slow
• Light: Low HP, Low Damage, Fast
• Balanced: Moderate HP, Damage, and Speed

Example: "My name is Hero and I want to be Heavy"`,
      prompt: 'Enter your character details',
      npcDescription: null,
      storeItems: []
    },
    tips: [
      'Choose your build wisely - it affects your entire journey',
      'Heavy builds are great for beginners',
      'You can find items during your adventure'
    ]
  });

  // Initialize game session from backend
  useEffect(() => {
    // Check if there's a stored session token
    const storedToken = localStorage.getItem('gameSessionToken');
    if (storedToken) {
      loadSession(storedToken);
    }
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
        coins: session.coins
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
      }
    }));
  };

  const updateGameStateFromSessionView = (sessionView) => {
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
        coins: sessionView.coins
      },
      stats: {
        maxHp: sessionView.maxHp,
        damage: sessionView.damage,
        speed: sessionView.speed
      },
      inventory: Array.isArray(sessionView.inventory) ? sessionView.inventory : [],
      story: {
        text: sessionView.messages?.join('\n\n') || 'Continue your adventure...',
        prompt: getPromptForPhase(sessionView.phase),
        npcDescription: sessionView.npcDescription || null,
        storeItems: sessionView.storeItems || []
      }
    }));
  };

  const handleCommand = async (command) => {
    if (!command.trim()) return;

    setLoading(true);
    setError(null);

    try {
      if (!sessionToken) {
        const response = await gameApi.startGameNatural(command);
        if (response.errorMessage) {
          setError(response.errorMessage);
        }
        if (response.gameData) {
          const token = response.gameData.sessionToken;
          setSessionToken(token);
          localStorage.setItem('gameSessionToken', token);
          await loadSession(token);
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

  // Helper functions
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
      WELCOME: "Type 'fight' to battle or 'shop' to visit the merchant",
      SHOP: "Shop: buy item [index], sell item [id], or done to leave",
      FIGHT: 'Fight: attack, dodge, rest, or switch weapon',
      STORY: "Story: type 'continue' to face your next challenge",
      REWARD: "Reward: type 'fight' to continue or 'shop' to visit the merchant",
      GAME_OVER: 'Game Over'
    };
    return prompts[phase] || 'Enter command';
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
        storyData={gameState.story}
        onCommand={handleCommand}
        loading={loading}
        error={error}
      />
      <TipsPanel tips={gameState.tips} />
    </div>
  );
}
