import React from 'react';

export default function StatsPanel({ stats }) {
  const { maxHp = 1200, damage = 800, speed = 120 } = stats;

  // Calculations for bars (can be changed)
  const hpPercent = Math.min((maxHp / 2000) * 100, 100);
  const damagePercent = Math.min((damage / 1000) * 100, 100);
  const speedPercent = Math.min((speed / 200) * 100, 100);

  return (
    <div className="stats-panel">
      <div className="stat-row">
        <div className="stat-label">
          <span>&gt; Max HP: {maxHp}</span>
        </div>
        <div className="bar">
          <div className="fill" style={{ width: `${hpPercent}%` }} />
        </div>
      </div>
      <div className="stat-row">
        <div className="stat-label">
          <span>&gt; Damage: {damage}</span>
        </div>
        <div className="bar">
          <div className="fill" style={{ width: `${damagePercent}%` }} />
        </div>
      </div>
      <div className="stat-row">
        <div className="stat-label">
          <span>&gt; Speed: {speed}</span>
        </div>
        <div className="bar">
          <div className="fill" style={{ width: `${speedPercent}%` }} />
        </div>
      </div>
    </div>
  );
}
