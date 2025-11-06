// API service for backend communication
const API_BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';

export const gameApi = {
  /**
   * Fetch a game session by token
   * @param {string} token - Session token
   * @returns {Promise<Object>} Full GameSession object
   */
  async getSession(token) {
    const response = await fetch(`${API_BASE_URL}/game/session/${token}`);
    if (!response.ok) {
      throw new Error(`Failed to fetch session: ${response.status}`);
    }
    return response.json();
  },

  /**
   * Get all sessions (for testing/debugging)
   * @returns {Promise<Array>} List of all GameSession objects
   */
  async getAllSessions() {
    const response = await fetch(`${API_BASE_URL}/game/sessions`);
    if (!response.ok) {
      throw new Error(`Failed to fetch sessions: ${response.status}`);
    }
    return response.json();
  },

  /**
   * Start a new game from natural language input
   * @param {string} userInput - Natural language description (name + build type)
   * @returns {Promise<Object>} NaturalLanguageResponse with game data
   */
  async startGameNatural(userInput) {
    const response = await fetch(`${API_BASE_URL}/game/start-natural`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ userInput })
    });
    if (!response.ok) {
      const errorData = await response.json();
      throw new Error(errorData.message || 'Failed to start game');
    }
    return response.json();
  },

  /**
   * Submit a player action (fight, shop, etc.)
   * @param {string} token - Session token
   * @param {string} userInput - Natural language command
   * @returns {Promise<Object>} SessionView with updated game state
   */
  async submitAction(token, userInput) {
    const response = await fetch(`${API_BASE_URL}/game/action`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ sessionToken: token, userInput })
    });
    if (!response.ok) {
      throw new Error(`Action failed: ${response.status}`);
    }
    return response.json();
  }
};

export default gameApi;
