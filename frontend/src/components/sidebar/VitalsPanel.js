import React from 'react';

export default function VitalsPanel({ player }) {
  const { hp = 80, maxHp = 100, stamina = 75, maxStamina = 100 } = player;
  
  const hpPercent = (hp / maxHp) * 100;
  const staminaPercent = (stamina / maxStamina) * 100;

  return (
    <div className="vitals">
      <div>
        <div className="stat-label">
          <span>Health</span>
          <span>{Math.round(hpPercent)}%</span>
        </div>
        <div className="bar">
          <div className="fill" style={{ width: `${hpPercent}%` }} />
        </div>
      </div>
      <div>
        <div className="stat-label">
          <span>Stamina</span>
          <span>{Math.round(staminaPercent)}%</span>
        </div>
        <div className="bar">
          <div className="fill" style={{ width: `${staminaPercent}%` }} />
        </div>
      </div>
    </div>
  );
}
