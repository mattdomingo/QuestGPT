import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import StartScreen from './StartScreen';
import GameScreen from './GameScreen';
import HelpScreen from './HelpScreen';
import CrudTest from './CrudTest';
import './App.css';

function App() {
  return (
    <Router>
      <div className="App">
        <Routes>
          <Route path="/" element={<StartScreen />} />
          <Route path="/game" element={<GameScreen />} />
          <Route path="/help" element={<HelpScreen />} />
          <Route path="/crud" element={<CrudTest />} />
        </Routes>
      </div>
    </Router>
  );
}

export default App;