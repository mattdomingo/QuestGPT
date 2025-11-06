import { useNavigate } from "react-router-dom";
import "./HelpScreen.css";

function HelpScreen() {
  const navigate = useNavigate();

  const handleBack = () => {
    navigate("/");
  };

  return (
    <div className="help-screen">
      <div className="help-content">
        <h1>HELP</h1>

        <div className="help-section">
          <h2>Game Flow</h2>
          <p>Story → Shop → Fight → Repeat</p>
        </div>

        <div className="help-section">
          <h2>Character Creation</h2>
          <p>Choose: heavy, light, or balanced</p>
        </div>

        <div className="help-section">
          <h2>Story Commands</h2>
          <p>attack, shop</p>
        </div>

        <div className="help-section">
          <h2>Shop Commands</h2>
          <p>specific shop commands here</p>
        </div>

        <div className="help-section">
          <h2>Fight Commands</h2>
          <p>specific fight commands here</p>
        </div>

        <button onClick={handleBack} className="back-button">
          BACK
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

export default HelpScreen;
