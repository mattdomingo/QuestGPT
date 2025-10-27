import React from 'react';
import './BuildScreen.css';

function StickFigure(){
  return (
    <svg viewBox="0 0 120 200">
      <circle cx="60" cy="30" r="18" stroke="#e6e6e6" strokeWidth="3" fill="none"/>
      <line x1="60" y1="48" x2="60" y2="120" stroke="#e6e6e6" strokeWidth="3"/>
      <line x1="60" y1="70" x2="30" y2="95" stroke="#e6e6e6" strokeWidth="3"/>
      <line x1="60" y1="70" x2="90" y2="95" stroke="#e6e6e6" strokeWidth="3"/>
      <line x1="60" y1="120" x2="40" y2="160" stroke="#e6e6e6" strokeWidth="3"/>
      <line x1="60" y1="120" x2="80" y2="160" stroke="#e6e6e6" strokeWidth="3"/>
    </svg>
  );
}

export default function BuildScreen(){
  return (
    <div className="build-screen">
      <aside className="sidebar">
        <img src="/logo_transparent_bg.png" alt="QuestGPT Logo" className="logo" />

        <div className="rank">
          <div className="title">Novice</div>
          <div className="level">Lvl 01</div>
          <div className="progress"><div className="fill" style={{width: '22%'}}/></div>
        </div>

        <div className="avatar">
          <StickFigure />
        </div>

        <div className="tabbar">
          <button className="active">Vitals</button>
          <button disabled>Items</button>
          <button disabled>Stats</button>
        </div>

        <div className="vitals">
          <div>
            <div className="stat-label"><span>Health</span><span>80%</span></div>
            <div className="bar"><div className="fill" style={{width:'80%'}}/></div>
          </div>
          <div>
            <div className="stat-label"><span>Stamina</span><span>75%</span></div>
            <div className="bar"><div className="fill" style={{width:'75%'}}/></div>
          </div>
        </div>

        <div className="coins">Coins: 280</div>
      </aside>

      <main className="content">
        <div className="center-inner">
          <div className="build-copy">
            <div className="title">Choose build type:</div>
            <p>Heavy: High HP, High Damage, Slow</p>
            <p>Light: Low HP, Low Damage, Fast</p>
            <p>Balanced: Moderate HP, Damage, and Speed</p>
          </div>
        </div>
        <div className="input-row">
          <input className="prompt-input" placeholder="Enter Heavy, Light or Balanced" />
        </div>
      </main>

      <aside className="tips">
        <h3>TIPS:</h3>
      </aside>
    </div>
  );
}
