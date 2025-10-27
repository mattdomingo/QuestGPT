import { useNavigate } from "react-router-dom";
import "./StartScreen.css";

function StartScreen() {
  const navigate = useNavigate();

  const handleStartGame = () => {
    navigate("/game");
  };

  const handleCredits = () => {
    // Will navigate to credits screen later
    console.log("Credits clicked");
  };

  const handleQuit = () => {
    // Will handle quit later
    console.log("Quit clicked");
  };

  const handleHelp = () => {
    // Will handle help later
    console.log("Help clicked");
  };

  return (
    <div className="start-screen">
      <img
        src="/logo_transparent_bg.png"
        alt="QuestGPT Logo"
        className="logo"
      />
      <button onClick={handleStartGame} className="play-button">
        PLAY
      </button>

      <div className="bottom-buttons">
        <button onClick={handleHelp} className="bottom-button">
          HELP
        </button>
        <button onClick={handleCredits} className="bottom-button">
          CREDITS
        </button>
        <button onClick={handleQuit} className="bottom-button">
          QUIT
        </button>
      </div>

      <img
        src="/transparent_treeline_1.png"
        alt="Treeline"
        className="treeline"
      />
    </div>
  );
}

export default StartScreen;
