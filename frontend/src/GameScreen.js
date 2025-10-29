import React, { useState } from 'react';
import GameSidebar from './components/sidebar/GameSidebar';
import StoryPanel from './components/story/StoryPanel';
import TipsPanel from './components/TipsPanel';
import './GameScreen.css';

export default function GameScreen() {
  // Mock game state can be replaced with real state management later
  const [gameState, setGameState] = useState({
    player: {
      rank: 'Novice',
      level: 1,
      levelProgress: 22,
      hp: 80,
      maxHp: 100,
      stamina: 75,
      maxStamina: 100,
      coins: 280
    },
    inventory: [
      // Empty initially, will populate as player progresses
      // Eg: { name: 'Enchanted Armor', bonus: '+260 HP' }
    ],
    stats: {
      maxHp: 1200,
      damage: 800,
      speed: 120
    },
    story: {
      text: `Choose build type:

Heavy: High HP, High Damage, Slow
Light: Low HP, Low Damage, Fast
Balanced: Moderate HP, Damage, and Speed`,
      prompt: 'Enter Heavy, Light or Balanced'
    },
    tips: [
      'Choose your build wisely - it affects your entire journey',
      'Heavy builds are great for beginners',
      'You can find items during your adventure'
    ]
  });

  const handleCommand = (command) => {
    console.log('Command received:', command);
    
    // Mock command handler
    // This is just to demonstrate the data flow
    
    // Example: Update story and player state based on command
    setGameState(prev => ({
      ...prev,
      story: {
        text: `You chose: ${command}\n\nYour journey begins...`,
        prompt: 'What do you do next?'
      },
      player: {
        ...prev.player,
        coins: prev.player.coins + 10 // Example: reward coins
      }
    }));
  };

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
      />
      <TipsPanel tips={gameState.tips} />
    </div>
  );
}
