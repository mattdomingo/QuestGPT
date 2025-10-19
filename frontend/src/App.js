import { useState } from "react";
import logo from './logo_trasnparent_bg.png';
import './App.css';

function App() {
  const [message, setMessage] = useState("");
  const [response, setResponse] = useState("");

  const handleClick = async () => {
    try {
      const response = await fetch("http://localhost:8080/api/signal", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ message }),
      });

      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`);
      }

      const data = await response.json();
      setResponse(data);
    } catch (error) {
      console.error("Error:", error);
      if (error.message === 'Failed to fetch' || error.name === 'TypeError') {
        setResponse({ message: "Backend is not running. Please start the server.", status: "error" });
      } else {
        setResponse({ message: `Error: ${error.message}`, status: "error" });
      }
    }
  };

  return (
    <div className="App">
      <header className="App-header">
        <img src={logo} className="App-logo" alt="logo" />
        <input
          type="text"
          value={message}
          onChange={e => setMessage(e.target.value)}
          placeholder="Enter your name"
          style={{ marginBottom: "10px", padding: "8px" }}
        />
        <button onClick={handleClick}>Send Request</button>
        <p>{response ? `${response.message} (Status: ${response.status})` : "Click the button to send message!"}</p>
      </header>
    </div>
  );
}

export default App;