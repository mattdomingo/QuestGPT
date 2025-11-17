import React, { useState } from 'react';
import VitalsPanel from './VitalsPanel';
import ItemsPanel from './ItemsPanel';
import StatsPanel from './StatsPanel';
import { TbCoinFilled } from "react-icons/tb";

//Function to draw character and change it as it progresses maybe?
function StickFigure() {
  return (
    <svg viewBox="0 0 120 200">
      <circle cx="60" cy="30" r="18" stroke="#e6e6e6" strokeWidth="3" fill="none" />
      <line x1="60" y1="48" x2="60" y2="120" stroke="#e6e6e6" strokeWidth="3" />
      <line x1="60" y1="70" x2="30" y2="95" stroke="#e6e6e6" strokeWidth="3" />
      <line x1="60" y1="70" x2="90" y2="95" stroke="#e6e6e6" strokeWidth="3" />
      <line x1="60" y1="120" x2="40" y2="160" stroke="#e6e6e6" strokeWidth="3" />
      <line x1="60" y1="120" x2="80" y2="160" stroke="#e6e6e6" strokeWidth="3" />
    </svg>
  );
}

export default function GameSidebar({ playerData, inventory, stats }) {
  const [activeTab, setActiveTab] = useState('vitals');
  
  const { rank = 'Novice', level = 1, levelProgress = 22, coins = 280 } = playerData;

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
          <div className="fill" style={{ width: `${levelProgress}%` }} />
        </div>
      </div>

      <div className="avatar">
        <StickFigure />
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
