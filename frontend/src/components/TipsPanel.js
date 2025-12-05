import React from 'react';

export default function TipsPanel({ tips = [], phase = 'WELCOME' }) {
  // Format phase name for display
  const formatPhaseName = (phaseName) => {
    return phaseName
      .split('_')
      .map(word => word.charAt(0) + word.slice(1).toLowerCase())
      .join(' ');
  };

  return (
    <aside className="tips">
      <h3>PHASE: {formatPhaseName(phase)}</h3>
      <h3 style={{ marginTop: '20px' }}>TIPS & ACTIONS:</h3>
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
