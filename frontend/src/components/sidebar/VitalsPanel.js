import React from 'react';
import { TbHeartFilled } from "react-icons/tb";
import { TbBoltFilled } from "react-icons/tb";

export default function VitalsPanel({ player }) {
  const { hp = 80, maxHp = 100, stamina = 75, maxStamina = 100 } = player;
  
  const hpPercent = (hp / maxHp) * 100;
  const staminaPercent = (stamina / maxStamina) * 100;

  return (
    <div className="vitals">
      <div>
        <div className="stat-label">
          <span><TbHeartFilled /> Health</span>
          <span>{hp} / {maxHp}</span>
        </div>
        <br></br>
        <div className="bar">
          <div className="fill" style={{ width: `${hpPercent}%` }} />
        </div>
        <br></br>
        <div className="stat-label">
        </div>
      </div>
      <div>
        <div className="stat-label">
          <span><TbBoltFilled /> Stamina</span>
          <span>{stamina} / {maxStamina}</span>
        </div>
        <br></br>
        <div className="bar">
          <div className="fill" style={{ width: `${staminaPercent}%` }} />
        </div>
        <br></br>
      </div>
    </div>
  );
}
