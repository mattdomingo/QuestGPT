import React from 'react';
import { GiAxeSword, GiLeatherArmor, GiFireGem, GiBackpack } from 'react-icons/gi';

const getItemIcon = (kind) => {
  const kindUpper = (kind || '').toUpperCase();
  switch (kindUpper) {
    case 'WEAPON':
      return <GiAxeSword />;
    case 'ARMOR':
      return <GiLeatherArmor />;
    case 'GEM':
      return <GiFireGem />;
    default:
      return <GiBackpack />;
  }
};

const getItemTypeColor = (kind) => {
  const kindUpper = (kind || '').toUpperCase();
  switch (kindUpper) {
    case 'WEAPON':
      return '#ff6b6b';
    case 'ARMOR':
      return '#4dabf7';
    case 'GEM':
      return '#da77f2';
    default:
      return '#ffd43b';
  }
};

export default function ItemsPanel({ inventory = [] }) {
  if (!Array.isArray(inventory) || inventory.length === 0) {
    return (
      <div className="items-panel">
        <p style={{ color: '#bdbdbd', fontSize: '0.9rem', margin: 0 }}>
          No items equipped
        </p>
      </div>
    );
  }

  return (
    <div className="items-panel">
      {inventory.map((item, index) => {
        const name = item?.name || 'Unknown Item';
        const kind = item?.kind || 'ITEM';
        const desc = item?.description || 'No description available';
        const typeColor = getItemTypeColor(kind);
        
        return (
          <div key={item.id ?? index} className="item-card" title={desc}>
            <div className="item-card-content">
              <div className="item-card-info">
                <div className="item-card-name">{name}</div>
                <div className="item-card-type" style={{ color: typeColor }}>
                  {kind.toUpperCase()}
                </div>
              </div>
              <div className="item-card-icon" style={{ color: typeColor }}>
                {getItemIcon(kind)}
              </div>
            </div>
          </div>
        );
      })}
    </div>
  );
}
