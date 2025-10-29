import React from 'react';

export default function ItemsPanel({ inventory = [] }) {
  if (inventory.length === 0) {
    return (
      <div className="items-panel">
        <p style={{ color: '#00000', fontSize: '0.9rem', margin: 0 }}>
          No items equipped
        </p>
      </div>
    );
  }

  return (
    <div className="items-panel">
      {inventory.map((item, index) => (
        <div key={index} className="item-entry">
          {item.name} {item.bonus && `[${item.bonus}]`}
        </div>
      ))}
    </div>
  );
}
