import { useState } from "react";
import "./CrudTest.css";

function CrudTest() {
  const [message, setMessage] = useState("");
  const [signalId, setSignalId] = useState("1");
  const [response, setResponse] = useState(null);
  const [loading, setLoading] = useState(false);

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
      const res = await fetch(`${API_BASE}/signals`);
      const data = await res.json();
      setResponse({ operation: "READ ALL", status: res.status, data });
    } catch (error) {
      setResponse({ error: "Failed to read signals: " + error.message });
    }
    setLoading(false);
  };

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

  return (
    <div className="crud-test">
      <h1>Database CRUD Test</h1>
      <p className="subtitle">Test your backend connection to the VM database</p>

      <div className="input-section">
        <div className="input-group">
          <label>Message:</label>
          <input
            type="text"
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            placeholder="Enter message text"
            disabled={loading}
          />
        </div>

        <div className="input-group">
          <label>Signal ID:</label>
          <input
            type="number"
            value={signalId}
            onChange={(e) => setSignalId(e.target.value)}
            placeholder="Enter ID (for Update/Delete)"
            disabled={loading}
            min="1"
          />
        </div>
      </div>

      <div className="button-grid">
        <button
          className="btn btn-create"
          onClick={handleCreate}
          disabled={loading}
        >
          ➕ CREATE
          <span className="btn-subtitle">Add new signal</span>
        </button>

        <button
          className="btn btn-read"
          onClick={handleRead}
          disabled={loading}
        >
          📖 READ
          <span className="btn-subtitle">Get all signals</span>
        </button>

        <button
          className="btn btn-update"
          onClick={handleUpdate}
          disabled={loading}
        >
          ✏️ UPDATE
          <span className="btn-subtitle">Modify signal #{signalId}</span>
        </button>

        <button
          className="btn btn-delete"
          onClick={handleDelete}
          disabled={loading}
        >
          🗑️ DELETE
          <span className="btn-subtitle">Remove signal #{signalId}</span>
        </button>
      </div>

      {loading && <div className="loading">Loading...</div>}

      {response && (
        <div className={`response ${response.error ? "error" : "success"}`}>
          <h3>Response:</h3>
          {response.error ? (
            <p className="error-message">{response.error}</p>
          ) : (
            <>
              <p>
                <strong>Operation:</strong> {response.operation}
              </p>
              <p>
                <strong>Status:</strong> {response.status}
              </p>
              <pre>{JSON.stringify(response.data, null, 2)}</pre>
            </>
          )}
        </div>
      )}
    </div>
  );
}

export default CrudTest;

