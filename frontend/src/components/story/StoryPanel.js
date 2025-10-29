import React, { useState } from 'react';

export default function StoryPanel({ storyData, onCommand }) {
  const [input, setInput] = useState('');
  const { text = '', prompt = 'Enter command' } = storyData;

  const handleSubmit = (e) => {
    e.preventDefault();
    if (input.trim()) {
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
        </div>
      </div>
      <div className="input-row">
        <form onSubmit={handleSubmit}>
          <input
            className="prompt-input"
            placeholder={prompt}
            value={input}
            onChange={(e) => setInput(e.target.value)}
            autoFocus
          />
        </form>
      </div>
    </main>
  );
}
