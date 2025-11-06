import React from 'react';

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
        const kind = item?.kind ? `(${item.kind})` : '';
        const desc = item?.description ? ` — ${item.description}` : '';
        return (
          <div key={item.id ?? index} className="item-entry">
            {name} {kind}{desc}
          </div>
        );
      })}
    </div>
  );
}
