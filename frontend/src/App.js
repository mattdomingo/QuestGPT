import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import StartScreen from './StartScreen';
import CrudTest from './CrudTest';
import './App.css';

function App() {
  return (
    <Router>
      <div className="App">
        <Routes>
          <Route path="/" element={<StartScreen />} />
          <Route path="/game" element={<CrudTest />} />
        </Routes>
      </div>
    </Router>
  );
}

export default App;