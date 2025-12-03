import React, { useEffect, useState } from 'react';
import './VictoryBanner.css';

export default function VictoryBanner({ show, onComplete }) {
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    if (show) {
      setVisible(true);
      // Auto-hide after animation completes
      const timer = setTimeout(() => {
        setVisible(false);
        if (onComplete) onComplete();
      }, 3000);
      return () => clearTimeout(timer);
    }
  }, [show, onComplete]);

  if (!visible) return null;

  return (
    <div className="victory-overlay">
      <div className="victory-banner">
        <div className="victory-text">
          <h1 className="victory-title">VICTORY!</h1>
          <p className="victory-subtitle">You have defeated your enemy</p>
        </div>
        <div className="victory-sparkles">
          {[...Array(12)].map((_, i) => (
            <div key={i} className="sparkle" style={{ '--delay': `${i * 0.1}s` }} />
          ))}
        </div>
      </div>
    </div>
  );
}
