import React, { useState } from 'react';

export default function StoryPanel({ storyData, onCommand, loading, error }) {
  const [input, setInput] = useState('');
  const { text = '', prompt = 'Enter command' } = storyData;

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
          {error && (
            <p style={{ color: '#ff6b6b', marginTop: '16px' }}>
              ⚠️ {error}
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
