import React from 'react';

export default function TipsPanel({ tips = [] }) {
  return (
    <aside className="tips">
      <h3>TIPS:</h3>
      {tips.length > 0 && (
        <ul style={{ paddingLeft: '20px', marginTop: '16px' }}>
          {tips.map((tip, index) => (
            <li key={index} style={{ marginBottom: '8px', fontSize: '0.9rem' }}>
              {tip}
            </li>
          ))}
        </ul>
      )}
    </aside>
  );
}
