import { useNavigate } from "react-router-dom";
import { useState, useEffect } from "react";
import "./StartScreen.css";

function StartScreen() {
  const navigate = useNavigate();
  const [showCredits, setShowCredits] = useState(false);
  const [fadeOut, setFadeOut] = useState(false);

  const handleStartGame = () => {
    navigate("/game");
  };

  const handleCredits = () => {
    setShowCredits(true);
    setFadeOut(false);
  };

  useEffect(() => {
    if (showCredits) {
      const audio = new Audio('/game_music.mp3');
      audio.currentTime = 12;
      audio.volume = 0.5;
      audio.play();

      let fadeOutInterval;

      const audioFadeTimer = setTimeout(() => {
        // Gradually fade out audio over 2 seconds
        const fadeOutDuration = 2000;
        const fadeOutSteps = 20;
        const stepDuration = fadeOutDuration / fadeOutSteps;
        const volumeStep = audio.volume / fadeOutSteps;

        fadeOutInterval = setInterval(() => {
          if (audio.volume > volumeStep) {
            audio.volume -= volumeStep;
          } else {
            audio.volume = 0;
            clearInterval(fadeOutInterval);
          }
        }, stepDuration);
      }, 11000);

      const fadeTimer = setTimeout(() => {
        setFadeOut(true);
      }, 12000);

      const hideTimer = setTimeout(() => {
        setShowCredits(false);
        setFadeOut(false);
      }, 13000);

      return () => {
        clearTimeout(audioFadeTimer);
        clearTimeout(fadeTimer);
        clearTimeout(hideTimer);
        if (fadeOutInterval) clearInterval(fadeOutInterval);
        audio.pause();
        audio.currentTime = 0;
      };
    }
  }, [showCredits]);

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

      {showCredits && (
        <div className={`credits-overlay ${fadeOut ? 'fade-out' : ''}`}>
          <div className="credits-content">
            <h1>QUESTGPT</h1>
            <h2>Credits</h2>

            <div className="credits-body">
              <h3>Sprint 0/1</h3>
              <p>Scrum Master: Aashit Paliwal</p>
              <p>Product Owner: Colin Shaw</p>
            </div>

            <div className="credits-body">
              <h3>Sprint 2</h3>
              <p>Scrum Master: Advait Menon</p>
              <p>Product Owner: Nathan Carino</p>
            </div>

            <div className="credits-body">
              <h3>Sprint 3</h3>
              <p>Scrum Master: Jackson Sprenger</p>
              <p>Product Owner: Matthew Domingo</p>
            </div>

            <div className="credits-body">
              <h3>Development Team</h3>
              <p>Aashit Paliwal</p>
              <p>Advait Menon</p>
              <p>Colin Shaw</p>
              <p>Jackson Sprenger</p>
              <p>Matthew Domingo</p>
              <p>Nathan Carino</p>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default StartScreen;
