import React, { useState } from 'react';

export default function StoryPanel({ storyData, onCommand, loading, error }) {
  const [input, setInput] = useState('');
  const { text = '', prompt = 'Enter command', npcDescription = null, storeItems = [] } = storyData;

  const handleSubmit = (e) => {
    e.preventDefault();
    if (input.trim() && !loading) {
      onCommand(input.trim());
      setInput('');
    }
  };

  return (
    <main className="content">
      <div className="center-inner">
        <div className="story-text">
          {text.split('\n').map((line, i) => (
            <p key={i}>{line}</p>
          ))}
          {npcDescription && (
            <p style={{ color: '#ffa500', marginTop: '16px', fontStyle: 'italic' }}>
              {npcDescription}
            </p>
          )}
          {storeItems && storeItems.length > 0 && (
            <div style={{ marginTop: '20px', color: '#e0e0e0' }}>
              <p style={{ color: '#ffb000', fontWeight: 'bold' }}>Available Items:</p>
              {storeItems.map((item, idx) => (
                <p key={idx} style={{ marginLeft: '16px', marginTop: '8px' }}>
                  <span style={{ color: '#4da6ff', fontWeight: 'bold' }}>{item.name}</span>
                  {' '}({item.kind}) - {item.price} coins
                  <br />
                  <span style={{ marginLeft: '16px', fontSize: '0.9em', color: '#b0b0b0' }}>
                    {item.description}
                  </span>
                </p>
              ))}
            </div>
          )}
          {error && (
            <p style={{ color: '#ff6b6b', marginTop: '16px' }}>
              {error}
            </p>
          )}
          {loading && (
            <p style={{ color: '#ffb000', marginTop: '16px' }}>
              Processing...
            </p>
          )}
        </div>
      </div>
      <div className="input-row">
        <form onSubmit={handleSubmit}>
          <input
            className="prompt-input"
            placeholder={prompt}
            value={input}
            onChange={(e) => setInput(e.target.value)}
            disabled={loading}
            autoFocus
          />
        </form>
      </div>
    </main>
  );
}
