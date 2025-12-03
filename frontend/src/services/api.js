// API service for backend communication
// Use relative path '/api' which works with:
// 1. package.json "proxy" in development (forwards to localhost:8080)
// 2. nginx/production serving frontend and proxying /api
const API_BASE_URL = process.env.REACT_APP_API_URL || '/api';

export const gameApi = {
  /**
   * Fetch a game session by token
   * @param {string} token - Session token
   * @returns {Promise<Object>} SessionView object with complete game state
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
   * Supports multi-step initialization (name first, then build type)
   * @param {string} userInput - Natural language description (name or build type)
   * @param {string} previousName - Name from previous step (if in step 2)
   * @returns {Promise<Object>} NaturalLanguageResponse with game data or partial state
   */
  async startGameNatural(userInput, previousName = null) {
    const body = { userInput };
    if (previousName) {
      body.previousName = previousName;
    }
    const response = await fetch(`${API_BASE_URL}/game/start-natural`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });
    let data = null;
    try { data = await response.json(); } catch (_) { /* no body */ }
    if (!response.ok && !data?.parsedName) {
      // Return a structured error object instead of throwing, so UI can show backend message
      return { errorMessage: data?.message || data?.errorMessage || `Start failed: ${response.status}` };
    }
    return data;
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
    let data = null;
    try { data = await response.json(); } catch (_) { /* no body */ }
    if (!response.ok) {
      // Return backend-provided error message if available (often { errorMessage, sessionView: null })
      return { errorMessage: data?.errorMessage || data?.message || `Action failed: ${response.status}`, sessionView: data?.sessionView ?? null };
    }
    // Some endpoints may return either SessionView directly or { sessionView, errorMessage }
    return data;
  },

  /**
   * Delete a game session and all associated data from the database
   * @param {string} token - Session token to delete
   * @returns {Promise<boolean>} True if deleted successfully, false otherwise
   */
  async deleteSession(token) {
    try {
      const response = await fetch(`${API_BASE_URL}/game/session/${token}`, {
        method: 'DELETE'
      });
      return response.ok || response.status === 404; // 404 is ok - session already gone
    } catch (e) {
      console.warn('Failed to delete session from server:', e);
      return false; // Continue with local cleanup even if server delete fails
    }
  }
};

export default gameApi;
