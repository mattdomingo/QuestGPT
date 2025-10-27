import { useState } from "react";
import "./CrudTest.css";

function CrudTest() {
  const [message, setMessage] = useState("");
  const [signalId, setSignalId] = useState("1");
  const [response, setResponse] = useState(null);
  const [loading, setLoading] = useState(false);
  
  // Game session state
  const [playerName, setPlayerName] = useState("TestPlayer");
  const [buildType, setBuildType] = useState("Heavy");

  const API_BASE = "http://localhost:8080/api";

  // CREATE - Add a new signal
  const handleCreate = async () => {
    if (!message.trim()) {
      setResponse({ error: "Please enter a message" });
      return;
    }

    setLoading(true);
    try {
      const res = await fetch(`${API_BASE}/signal`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ message }),
      });
      const data = await res.json();
      setResponse({ operation: "CREATE", status: res.status, data });
      setMessage(""); // Clear input after success
    } catch (error) {
      setResponse({ error: "Failed to create signal: " + error.message });
    }
    setLoading(false);
  };

  // READ - Get all signals
  const handleRead = async () => {
    setLoading(true);
    try {
      const res = await fetch(`${API_BASE}/signals`); //make http request to get all signals
      const data = await res.json(); //parse JSON string to JavaScript object
      setResponse({ operation: "READ ALL SIGNALS", status: res.status, data }); //update UI with the response in JSON format
    } catch (error) {
      setResponse({ error: "Failed to read signals: " + error.message });
    }
    setLoading(false);
  };

  // READ SESSIONS - Get all game sessions
  const handleReadSessions = async () => {
    setLoading(true);
    try {
      const res = await fetch(`${API_BASE}/game/sessions`); //make http request to get all sessions
      const data = await res.json(); //parse JSON string to JavaScript object
      setResponse({ operation: "READ ALL SESSIONS", status: res.status, data }); //update UI with the response in JSON format
    } catch (error) {
      setResponse({ error: "Failed to read sessions: " + error.message });
    }
    setLoading(false);
  };

  /*
  Example response:
  res = {
  status: 200,
  ok: true,
  headers: { ... },
  body: '[{"id":1,"message":"first seed", ...}]'  // JSON string
  }

  data = [
  { id: 1, message: "first seed", ... },
  { id: 2, message: "second seed", ... },
  { id: 3, message: "Hello World", ... }
  ]
  
  response = {
  operation: "READ ALL",
  status: 200,
  data: [
    { id: 1, message: "first seed", ... },
    { id: 2, message: "second seed", ... },
    { id: 3, message: "Hello World", ... }
  ]
}
*/
  // UPDATE - Modify an existing signal
  const handleUpdate = async () => {
    if (!message.trim()) {
      setResponse({ error: "Please enter a new message" });
      return;
    }

    setLoading(true);
    try {
      const res = await fetch(`${API_BASE}/signal/${signalId}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ message }),
      });
      const data = await res.json();
      setResponse({ operation: "UPDATE", status: res.status, data });
      setMessage(""); // Clear input after success
    } catch (error) {
      setResponse({ error: "Failed to update signal: " + error.message });
    }
    setLoading(false);
  };

  // DELETE - Remove a signal
  const handleDelete = async () => {
    setLoading(true);
    try {
      const res = await fetch(`${API_BASE}/signal/${signalId}`, {
        method: "DELETE",
      });
      const data = await res.json();
      setResponse({ operation: "DELETE", status: res.status, data });
    } catch (error) {
      setResponse({ error: "Failed to delete signal: " + error.message });
    }
    setLoading(false);
  };

  // NEW USER - Simulate cold start by creating a new game session
  const handleNewUser = async () => {
    if (!playerName.trim()) {
      setResponse({ error: "Please enter a player name" });
      return;
    }

    setLoading(true);
    try {
      const res = await fetch(`${API_BASE}/game/start`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ 
          playerName: playerName,
          buildType: buildType 
        }),
      });
      const data = await res.json();
      setResponse({ 
        operation: "NEW USER (Cold Start)", 
        status: res.status, 
        data,
        note: "Save the sessionToken to load this game later!"
      });
      
      // Optionally store token in message field for easy loading
      if (data.sessionToken) {
        setMessage(data.sessionToken);
      }
    } catch (error) {
      setResponse({ error: "Failed to create new user: " + error.message });
    }
    setLoading(false);
  };

  // LOAD SESSION - Simulate game load by retrieving session with token
  const handleLoadSession = async () => {
    if (!message.trim()) {
      setResponse({ error: "Please enter a session token in the Message field" });
      return;
    }

    setLoading(true);
    try {
      const res = await fetch(`${API_BASE}/game/session/${message.trim()}`);
      
      if (res.status === 401) {
        setResponse({ 
          operation: "LOAD SESSION", 
          status: res.status, 
          error: "Session token is invalid, expired, or not found" 
        });
      } else {
        const data = await res.json();
        setResponse({ 
          operation: "LOAD SESSION (Game Load)", 
          status: res.status, 
          data 
        });
      }
    } catch (error) {
      setResponse({ error: "Failed to load session: " + error.message });
    }
    setLoading(false);
  };

  return (
    <div className="crud-test">
      <h1>Database CRUD Test</h1>
      <p>Test your backend connection to the VM database</p>

      <div className="input-section">
        <div>
          <label htmlFor="message-input">Message / Token:</label>
          <input
            id="message-input"
            type="text"
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            placeholder="Enter message or session token"
            disabled={loading}
          />
        </div>

        <div>
          <label htmlFor="signal-id-input">Signal ID:</label>
          <input
            id="signal-id-input"
            type="number"
            value={signalId}
            onChange={(e) => setSignalId(e.target.value)}
            placeholder="Enter ID (for Update/Delete)"
            disabled={loading}
            min="1"
          />
        </div>
      </div>

      <h2 style={{ marginTop: "30px", color: "#4CAF50" }}>Game Session Testing</h2>
      <div className="input-section">
        <div>
          <label htmlFor="player-name-input">Player Name:</label>
          <input
            id="player-name-input"
            type="text"
            value={playerName}
            onChange={(e) => setPlayerName(e.target.value)}
            placeholder="Enter player name"
            disabled={loading}
          />
        </div>

        <div>
          <label htmlFor="build-type-select">Build Type:</label>
          <select
            id="build-type-select"
            value={buildType}
            onChange={(e) => setBuildType(e.target.value)}
            disabled={loading}
            style={{ padding: "8px", fontSize: "14px" }}
          >
            <option value="Heavy">Heavy (High HP, High Damage, Slow)</option>
            <option value="Light">Light (Low HP, Low Damage, Fast)</option>
            <option value="Balanced">Balanced (Moderate Stats)</option>
          </select>
        </div>
      </div>

      <div className="button-section" style={{ marginBottom: "20px" }}>
        <button 
          onClick={handleNewUser} 
          disabled={loading} 
          style={{ backgroundColor: "#2196F3", fontWeight: "bold" }}
        >
          NEW USER (Cold Start)
        </button>
        <button 
          onClick={handleLoadSession} 
          disabled={loading} 
          style={{ backgroundColor: "#FF9800", fontWeight: "bold" }}
        >
          LOAD SESSION (Game Load)
        </button>
        <button 
          onClick={handleReadSessions} 
          disabled={loading} 
          style={{ backgroundColor: "#4CAF50" }}
        >
          READ ALL SESSIONS
        </button>
      </div>

      <h2 style={{ marginTop: "30px" }}>Signal CRUD Testing</h2>
      <div className="button-section">
        <button onClick={handleCreate} disabled={loading}>
          CREATE
        </button>
        <button onClick={handleRead} disabled={loading}>
          READ SIGNALS
        </button>
        <button onClick={handleUpdate} disabled={loading}>
          UPDATE
        </button>
        <button onClick={handleDelete} disabled={loading}>
          DELETE
        </button>
      </div>

      {loading && <div className="loading">Loading...</div>}

      {response && (
        <div className="response">
          <h3>Response:</h3>
          {response.error ? (
            <p className="error">{response.error}</p>
          ) : (
            <>
              <p>
                <strong>Operation:</strong> {response.operation}
              </p>
              <p>
                <strong>Status:</strong> {response.status}
              </p>
              {response.note && (
                <p style={{ color: "#FF9800", fontWeight: "bold" }}>
                  💡 {response.note}
                </p>
              )}
              <pre>{JSON.stringify(response.data, null, 2)}</pre>
            </>
          )}
        </div>
      )}
    </div>
  );
}

export default CrudTest;

