/**
 * api.js — Backend Communication Layer
 *
 * This file is the ONLY place in the frontend that knows the backend URL.
 * All fetch() calls live here. app.js never calls fetch() directly.
 *
 * Same pattern as ClaudeService.java on the backend:
 *   one file owns one external integration.
 *
 * HOW TO SWITCH ENVIRONMENTS:
 *   Development: BACKEND_URL = http://localhost:8080
 *   Production:  BACKEND_URL = https://vita-api.railway.app
 *   Just change this one constant.
 */

// ── CONFIGURATION ─────────────────────────────────────────────────────────────

/**
 * Detects environment automatically:
 *   - If running on localhost → use local backend
 *   - If running on GitHub Pages → use Railway backend
 *
 * Update the Railway URL when you deploy.
 */
const BACKEND_URL = window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1'
  ? 'http://localhost:8080'
  : 'https://your-app.railway.app'; // TODO: update when deployed to Railway

// ── API CALLS ─────────────────────────────────────────────────────────────────

const api = {

  /**
   * Send a chat message to the backend.
   * Backend builds context, calls Claude, returns response.
   *
   * @param {string} message       - user's text input
   * @param {string|null} photoB64 - base64 image string, or null
   * @param {string|null} mediaType - "image/jpeg" etc, or null
   * @returns {Promise<{reply: string, parsedLog: object|null, tokensUsed: number}>}
   */
  async chat(message, photoB64 = null, mediaType = null) {
    const conversationHistory = db.getConversationHistory();

    const body = {
      message,
      photoBase64: photoB64,
      photoMediaType: mediaType,
      conversationHistory,
      healthProfile: db.getProfile()
    };

    const response = await fetch(`${BACKEND_URL}/api/v1/chat`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });

    if (!response.ok) {
      const error = await response.text();
      throw new Error(`Chat API error ${response.status}: ${error}`);
    }

    return response.json();
    // Returns: { reply, parsedLog, tokensUsed }
  },

  /**
   * Save a log entry to the backend (and localStorage via db.js).
   *
   * Phase 1: Backend is in-memory, localStorage is source of truth.
   * Phase 2: Backend persists to Supabase, localStorage is a cache.
   */
  async saveLog(entry) {
    // Always save locally first — works offline
    const saved = db.saveLog(entry);

    // Then sync to backend (fire-and-forget in Phase 1)
    try {
      await fetch(`${BACKEND_URL}/api/v1/logs`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(saved)
      });
    } catch (e) {
      // Backend sync failed — that's ok in Phase 1, local is source of truth
      console.warn('Backend sync failed, log saved locally only:', e.message);
    }

    return saved;
  },

  /**
   * Quick connectivity check — hits GET /api/v1/health
   * Useful to show a status indicator in the UI.
   */
  async checkHealth() {
    try {
      const response = await fetch(`${BACKEND_URL}/api/v1/health`);
      return response.ok;
    } catch {
      return false;
    }
  }
};
