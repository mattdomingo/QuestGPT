import React, { useState, useRef, useEffect } from 'react';
import VictoryBanner from './VictoryBanner';

export default function StoryPanel({
  messages,
  npcDescription,
  storeItems,
  prompt,
  onCommand,
  loading,
  error, phase, showVictory
}) {
  const [input, setInput] = useState('');
  const scrollRef = useRef(null);
  const inputRef = useRef(null);

  // Auto-scroll to bottom when new messages arrive
  useEffect(() => {
    if (scrollRef.current) {
      scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
    }
  }, [messages]);

  // Maintain focus on input after messages update
  useEffect(() => {
    if (inputRef.current && !loading) {
      inputRef.current.focus();
    }
  }, [messages, loading]);

  const classifyMessage = (text = '') => {
    const lower = text.toLowerCase();
    // Highest priority: damage taken
    if (lower.match(/damage received|damage taken|you have fallen|defeated|fallen to the/)) {
      return 'message-damage-taken';
    }
    // Stamina loss
    if (lower.match(/enemy stamina:\s*-\d+|-\d+\s*stamina|not enough stamina/)) {
      return 'message-stamina-loss';
    }
    // Positive: heals, stamina gain, damage dealt
    if (lower.match(/stamina recovered|stamina:\s*\+\d+|\+\d+\s*stamina|heal|recovered|damage dealt|direct hit/)) {
      return 'message-positive';
    }
    return '';
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (input.trim() && !loading) {
      onCommand(input.trim());
      setInput('');
    }
  };

  return (
    <main className="content">
      <VictoryBanner show={showVictory} />
      <div className="message-scroll-container" ref={scrollRef}>
        <div className={`messages-list ${phase === 'REWARD' ? 'reward-phase' : ''}`}>
          {messages.map(msg => (
          <div
            key={msg.id}
            className={`message ${msg.isUser ? 'user-message' : `message-${msg.type}`} ${classifyMessage(msg.text)}`}
          >
              {msg.isUser && <span className="message-indicator">&gt;</span>}
              {msg.text}
            </div>
          ))}
          {npcDescription && (
            <div className="message message-npc">
              {npcDescription}
            </div>
          )}
          {storeItems && storeItems.length > 0 && (
            <div className="store-items-container">
              <p className="store-items-title">Available Items:</p>
              {storeItems.map((item, idx) => (
                <div key={idx} className="store-item">
                  <span className="item-name">{item.name}</span>
                  {' '}({item.kind}) - {item.price} coins
                  <br />
                  <span className="item-description">
                    {item.description}
                  </span>
                </div>
              ))}
            </div>
          )}
          {error && (
            <div className="message message-error">
              {error}
            </div>
          )}
          {loading && (
            <div className="message message-loading">
              Processing...
            </div>
          )}
        </div>
      </div>
      <div className="input-row">
        <form onSubmit={handleSubmit}>
          <input
            ref={inputRef}
            className="prompt-input"
            placeholder={prompt || 'Enter command'}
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
