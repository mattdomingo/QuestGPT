import logo from './logo.svg';
import './App.css';
import { useState } from 'react';

function App() {
  const [message, setMessage] = useState("");
  const handleClick = async () => {
    try {
      const response = await fetch('http://localhost:8080/hello?name=Frontend');
      const data = await response.text();
      setMessage(data);
    } catch (error) {
      console.error('Error fetching message:', error);
      setMessage("Error connecting to backend");
    }
  };
  return (
    <div className="App">
      <header className="App-header">
        <img src={logo} className="App-logo" alt="logo" />
        <button onClick={handleClick}>Happy Little Button</button>
        <p>{message || "Click the button to talk to Spring Boot!"}</p>
      </header>
    </div>
  );
}

export default App;