/**
 * db.js — Storage Abstraction Layer
 *
 * THE KEY ARCHITECTURAL DECISION:
 * The rest of the app (app.js, api.js) NEVER touches localStorage directly.
 * They always call db.getLogs(), db.saveLog(), etc.
 *
 * This means when we move to Supabase (Phase 2), we only change THIS file.
 * app.js and api.js stay identical.
 *
 * This pattern is called the "Repository Pattern" — the same pattern
 * we use in the Java backend with LogRepository.java.
 * Consistent pattern across frontend and backend = good engineering.
 *
 * KEYS USED IN LOCALSTORAGE:
 *   vita_profile          — user health profile object
 *   vita_logs             — array of all log entries
 *   vita_conversation     — recent conversation history array
 */

const db = {

  // ── PROFILE ──────────────────────────────────────────────────────────

  getProfile() {
    const raw = localStorage.getItem('vita_profile');
    return raw ? JSON.parse(raw) : {
      // Default profile — user can update via settings
      name: 'User',
      ldl: 173,
      hdl: 45,
      triglycerides: 148,
      totalCholesterol: 245,
      proteinGoalMin: 130,
      proteinGoalMax: 150,
      notes: 'Reduce saturated fat. Max 1 egg yolk per 2-3 days.'
    };
  },

  saveProfile(profile) {
    localStorage.setItem('vita_profile', JSON.stringify(profile));
  },

  // ── LOGS ─────────────────────────────────────────────────────────────

  getAllLogs() {
    const raw = localStorage.getItem('vita_logs');
    return raw ? JSON.parse(raw) : [];
  },

  getTodaysLogs() {
    const today = new Date().toISOString().split('T')[0]; // "2026-03-10"
    return this.getAllLogs().filter(log => log.date === today);
  },

  getLogsForDateRange(days) {
    const logs = this.getAllLogs();
    const cutoff = new Date();
    cutoff.setDate(cutoff.getDate() - days);
    return logs.filter(log => new Date(log.date) >= cutoff);
  },

  saveLog(entry) {
    const logs = this.getAllLogs();
    // Generate ID if missing
    if (!entry.id) {
      entry.id = crypto.randomUUID();
    }
    // Set date if missing
    if (!entry.date) {
      entry.date = new Date().toISOString().split('T')[0];
    }
    if (!entry.time) {
      entry.time = new Date().toTimeString().slice(0, 5); // "14:30"
    }
    logs.push(entry);
    localStorage.setItem('vita_logs', JSON.stringify(logs));
    return entry;
  },

  deleteLog(id) {
    const logs = this.getAllLogs().filter(log => log.id !== id);
    localStorage.setItem('vita_logs', JSON.stringify(logs));
  },

  // ── CONVERSATION HISTORY ─────────────────────────────────────────────

  getConversationHistory() {
    const raw = localStorage.getItem('vita_conversation');
    return raw ? JSON.parse(raw) : [];
  },

  /**
   * Save conversation history, keeping only the last N messages.
   * This is our token cap for conversation context.
   * N = 10 keeps ~600 tokens of history (well within our 1400 token budget).
   */
  saveConversationHistory(messages, maxMessages = 10) {
    const trimmed = messages.slice(-maxMessages);
    localStorage.setItem('vita_conversation', JSON.stringify(trimmed));
  },

  addMessageToHistory(role, content) {
    const history = this.getConversationHistory();
    history.push({ role, content });
    this.saveConversationHistory(history);
  },

  clearConversation() {
    localStorage.removeItem('vita_conversation');
  },

  // ── DAILY SUMMARY (for context building) ─────────────────────────────

  /**
   * Returns a compact summary per day for the past N days.
   * This is what gets injected into Claude's memory layer.
   * Kept small: one line per day, just totals.
   */
  getDailySummaries(days = 7) {
    const logs = this.getLogsForDateRange(days);
    const byDate = {};

    logs.forEach(log => {
      if (!byDate[log.date]) {
        byDate[log.date] = { calories: 0, protein: 0, workouts: 0, entries: 0 };
      }
      const day = byDate[log.date];
      day.entries++;
      if (log.parsed) {
        day.calories += log.parsed.calories  || 0;
        day.protein  += log.parsed.proteinG  || 0;
        if (log.type === 'workout') day.workouts++;
      }
    });

    // Format as compact strings for the system prompt
    return Object.entries(byDate)
      .sort(([a], [b]) => b.localeCompare(a)) // most recent first
      .map(([date, stats]) =>
        `${date}: ${stats.calories}kcal, ${stats.protein}g protein, ${stats.workouts} workout(s)`
      );
  }
};
