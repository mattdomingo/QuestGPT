import React, { useState } from 'react';
import VitalsPanel from './VitalsPanel';
import ItemsPanel from './ItemsPanel';
import StatsPanel from './StatsPanel';
import { TbCoinFilled } from "react-icons/tb";

const TIER_COLORS = {
  1: '#4CAF50', // Green
  2: '#2196F3', // Blue
  3: '#FFD700'  // Gold
};

function romanNumToInt(roman) {
  const romanMap = {
    'I': 1, 'V': 5, 'X': 10, 'L': 50, 'C': 100
  };

  let result = 0;
  for (let i = 0; i < roman.length; i++) {
    const current = romanMap[roman[i]];
    const next = romanMap[roman[i + 1]];

    if (next && current < next) {
      result -= current;
    } else {
      result += current;
    }
  }
  return result;
}

function extractEquipmentLevels(inventory) {
  const levels = { weaponLevel: 1, armorLevel: 1, gemLevel: 1 };

  if (!inventory || !Array.isArray(inventory)) {
    return levels;
  }

  inventory.forEach(item => {
    if (!item || !item.name) return;

    const romanMatch = item.name.match(/\s([IVX]+)$/);

    if (romanMatch) {
      const level = romanNumToInt(romanMatch[1]);

      if (item.kind === 'WEAPON') levels.weaponLevel = level;
      else if (item.kind === 'ARMOR') levels.armorLevel = level;
      else if (item.kind === 'GEM') levels.gemLevel = level;
    }
  });

  return levels;
}

function getEquipmentTier(level) {
  const safeLevel = Math.max(1, level || 1);
  if (safeLevel <= 3) return 1;
  if (safeLevel <= 6) return 2;
  return 3;
}

function getTierColor(tier) {
  return TIER_COLORS[tier] || TIER_COLORS[1];
}

function renderGem(tier) {
  const color = getTierColor(tier);

  switch(tier) {
    case 1:
      return (
        <g key="gem-tier1">
          <circle cx="60" cy="22" r="3" fill={color} />
        </g>
      );

    case 2:
      return (
        <g key="gem-tier2">
          <circle cx="60" cy="22" r="6" fill={color} opacity="0.3" />
          <circle cx="60" cy="22" r="4" fill={color} />
        </g>
      );

    case 3:
      return (
        <g key="gem-tier3">
          <circle cx="60" cy="22" r="8" fill={color} opacity="0.2" />
          <circle cx="60" cy="22" r="5" fill={color} opacity="0.4" />
          <circle cx="60" cy="22" r="3" fill={color} />
        </g>
      );

    default:
      return null;
  }
}

function renderWeapon(tier) {
  const color = getTierColor(tier);

  switch(tier) {
    case 1:
      return (
        <g key="weapon-tier1">
          <line x1="90" y1="95" x2="90" y2="65" stroke={color} strokeWidth="2" />
          <line x1="85" y1="85" x2="95" y2="85" stroke={color} strokeWidth="2" />
        </g>
      );

    case 2:
      return (
        <g key="weapon-tier2">
          <line x1="90" y1="95" x2="90" y2="60" stroke={color} strokeWidth="2.5" />
          <line x1="83" y1="83" x2="97" y2="83" stroke={color} strokeWidth="2.5" />
        </g>
      );

    case 3: 
      return (
        <g key="weapon-tier3">
          <line x1="90" y1="95" x2="90" y2="55" stroke={color} strokeWidth="3" />
          <line x1="82" y1="80" x2="98" y2="80" stroke={color} strokeWidth="3" />
        </g>
      );

    default:
      return null;
  }
}

function renderArmor(tier) {
  const color = getTierColor(tier);

  switch(tier) {
    case 1:
      return (
        <g key="armor-tier1">
          <line x1="60" y1="70" x2="60" y2="110" stroke={color} strokeWidth="6" />
          <line x1="60" y1="70" x2="45" y2="82" stroke={color} strokeWidth="6" />
          <line x1="60" y1="70" x2="75" y2="82" stroke={color} strokeWidth="6" />
        </g>
      );

    case 2:
      return (
        <g key="armor-tier2">
          <line x1="60" y1="70" x2="60" y2="110" stroke={color} strokeWidth="7" />
          <line x1="60" y1="70" x2="45" y2="82" stroke={color} strokeWidth="7" />
          <line x1="60" y1="70" x2="75" y2="82" stroke={color} strokeWidth="7" />
        </g>
      );

    case 3:
      return (
        <g key="armor-tier3">
          <line x1="60" y1="70" x2="60" y2="110" stroke={color} strokeWidth="8" />
          <line x1="60" y1="70" x2="45" y2="82" stroke={color} strokeWidth="8" />
          <line x1="60" y1="70" x2="75" y2="82" stroke={color} strokeWidth="8" />
        </g>
      );

    default:
      return null;
  }
}

function StickFigure({ inventory = [] }) {
  const equipmentLevels = extractEquipmentLevels(inventory);

  const weaponTier = getEquipmentTier(equipmentLevels.weaponLevel);
  const armorTier = getEquipmentTier(equipmentLevels.armorLevel);
  const gemTier = getEquipmentTier(equipmentLevels.gemLevel);

  return (
    <svg viewBox="0 0 120 200">
      <circle cx="60" cy="30" r="18" stroke="#e6e6e6" strokeWidth="3" fill="none" />
      <line x1="60" y1="48" x2="60" y2="120" stroke="#e6e6e6" strokeWidth="3" />
      <line x1="60" y1="70" x2="30" y2="95" stroke="#e6e6e6" strokeWidth="3" />
      <line x1="60" y1="70" x2="90" y2="95" stroke="#e6e6e6" strokeWidth="3" />
      <line x1="60" y1="120" x2="40" y2="160" stroke="#e6e6e6" strokeWidth="3" />
      <line x1="60" y1="120" x2="80" y2="160" stroke="#e6e6e6" strokeWidth="3" />

      {renderGem(gemTier)}
      {renderArmor(armorTier)}
      {renderWeapon(weaponTier)}
    </svg>
  );
}

// Calculate XP bar fill percentage from enemies defeated
// Player levels up every 3 enemies, so bar fills 33.33% per enemy
function calculateXPBarFill(enemiesDefeated) {
  if (!enemiesDefeated || enemiesDefeated === 0) return 0;
  const enemiesInCurrentLevel = enemiesDefeated % 3;
  return (enemiesInCurrentLevel / 3) * 100;
}

export default function GameSidebar({ playerData, inventory, stats }) {
  const [activeTab, setActiveTab] = useState('vitals');

  const { rank = 'Novice', level = 1, coins = 280, enemiesDefeated = 0 } = playerData;
  const xpBarFill = calculateXPBarFill(enemiesDefeated);

  const renderPanel = () => {
    switch (activeTab) {
      case 'vitals':
        return <VitalsPanel player={playerData} />;
      case 'items':
        return <ItemsPanel inventory={inventory} />;
      case 'stats':
        return <StatsPanel stats={stats} />;
      default:
        return <VitalsPanel player={playerData} />;
    }
  };

  // Renders sidebar with logo, rank, avatar, tab bar, selected panel, and coins
  return (
    <aside className="sidebar">
      <img src="/logo_transparent_bg.png" alt="QuestGPT Logo" className="logo" />

      <div className="rank">
        <div className="title">{rank}</div>
        <div className="level">Lvl {String(level).padStart(2, '0')}</div>
        <div className="progress">
          <div className="fill" style={{ width: `${xpBarFill}%` }} />
        </div>
      </div>

      <div className="avatar">
        <StickFigure inventory={inventory} />
      </div>

      <div className="tabbar">
        <button
          className={activeTab === 'vitals' ? 'active' : ''}
          onClick={() => setActiveTab('vitals')}
        >
          Vitals
        </button>
        <button
          className={activeTab === 'items' ? 'active' : ''}
          onClick={() => setActiveTab('items')}
        >
          Items
        </button>
        <button
          className={activeTab === 'stats' ? 'active' : ''}
          onClick={() => setActiveTab('stats')}
        >
          Stats
        </button>
      </div>

      {renderPanel()}

      <div className="coins"><TbCoinFilled /> {coins}</div>
    </aside>
  );
}
