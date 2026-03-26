/**
 * app.js — UI Logic
 *
 * Responsibilities:
 *   - Render messages to the screen
 *   - Handle user input (text, photo, quick-log buttons)
 *   - Coordinate between db.js (storage) and api.js (backend)
 *   - Manage UI state (loading, errors)
 *
 * This file has NO knowledge of:
 *   - How data is stored (that's db.js)
 *   - How API calls work (that's api.js)
 *   - Claude or Anthropic (that's the backend)
 */

// ── STATE ─────────────────────────────────────────────────────────────────────

let currentPhotoB64   = null;
let currentMediaType  = null;
let isLoading         = false;

// ── DOM REFERENCES ────────────────────────────────────────────────────────────

const messagesEl      = document.getElementById('messages');
const messageInput    = document.getElementById('messageInput');
const sendBtn         = document.getElementById('sendBtn');
const photoBtn        = document.getElementById('photoBtn');
const photoInput      = document.getElementById('photoInput');
const photoPreview    = document.getElementById('photoPreview');
const profileBtn      = document.getElementById('profileBtn');
const settingsPanel   = document.getElementById('settingsPanel');
const settingsOverlay = document.getElementById('settingsOverlay');
const closeSettingsBtn = document.getElementById('closeSettingsBtn');
const saveSettingsBtn  = document.getElementById('saveSettingsBtn');

// ── INIT ──────────────────────────────────────────────────────────────────────

/**
 * Runs when the page loads.
 * Restores conversation history and shows a welcome message if new.
 */
async function init() {
  const history = db.getConversationHistory();

  if (history.length === 0) {
    // First visit — show welcome
    addMessageToUI('assistant',
      `Hi! I'm VITA, your personal health assistant. 👋\n\n` +
      `I know your health profile and goals. You can:\n` +
      `• Log meals, workouts, supplements, or health metrics\n` +
      `• Snap a photo of your food\n` +
      `• Ask me anything about your nutrition\n` +
      `• Tap "📋 My Day" for a daily summary\n\n` +
      `What would you like to log first?`
    );
  } else {
    // Returning user — restore messages
    history.forEach(msg => addMessageToUI(msg.role, msg.content, false));
    scrollToBottom();
  }

  // Check backend connectivity
  const healthy = await api.checkHealth();
  if (!healthy) {
    console.warn('Backend not reachable — check that Spring Boot is running on localhost:8080');
  }
}

// ── MESSAGE RENDERING ─────────────────────────────────────────────────────────

/**
 * Adds a message bubble to the UI.
 * @param {string} role       - "user" or "assistant"
 * @param {string} content    - message text
 * @param {boolean} save      - whether to save to conversation history
 * @param {string|null} imgSrc - optional image to show above message
 */
function addMessageToUI(role, content, save = true, imgSrc = null) {
  const wrapper = document.createElement('div');
  wrapper.className = `msg ${role}`;

  const label = document.createElement('div');
  label.className = 'msg-label';
  label.textContent = role === 'user' ? 'you' : 'vita';

  const bubble = document.createElement('div');
  bubble.className = 'msg-bubble';

  if (imgSrc) {
    const img = document.createElement('img');
    img.src = imgSrc;
    img.alt = 'Uploaded photo';
    bubble.appendChild(img);
  }

  const text = document.createElement('span');
  text.textContent = content;
  bubble.appendChild(text);

  const time = document.createElement('div');
  time.className = 'msg-time';
  time.textContent = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

  wrapper.appendChild(label);
  wrapper.appendChild(bubble);
  wrapper.appendChild(time);
  messagesEl.appendChild(wrapper);

  if (save) {
    db.addMessageToHistory(role, content);
  }

  scrollToBottom();
}

function showTypingIndicator() {
  const el = document.createElement('div');
  el.className = 'msg assistant';
  el.id = 'typing';
  el.innerHTML = `
    <div class="msg-label">vita</div>
    <div class="typing-indicator">
      <span></span><span></span><span></span>
    </div>`;
  messagesEl.appendChild(el);
  scrollToBottom();
}

function removeTypingIndicator() {
  document.getElementById('typing')?.remove();
}

function scrollToBottom() {
  messagesEl.scrollTop = messagesEl.scrollHeight;
}

// ── SEND MESSAGE ──────────────────────────────────────────────────────────────

async function sendMessage() {
  if (isLoading) return;

  const text = messageInput.value.trim();
  if (!text && !currentPhotoB64) return;

  // Show user message
  const displayText = text || '(photo)';
  addMessageToUI('user', displayText, true,
    currentPhotoB64 ? `data:${currentMediaType};base64,${currentPhotoB64}` : null
  );

  // Clear input
  messageInput.value = '';
  messageInput.style.height = 'auto';
  clearPhoto();

  // Show typing
  isLoading = true;
  sendBtn.disabled = true;
  showTypingIndicator();

  try {
    const response = await api.chat(text, currentPhotoB64, currentMediaType);

    removeTypingIndicator();
    addMessageToUI('assistant', response.reply);

    // If Claude detected a loggable item, save it
    if (response.parsedLog) {
      await api.saveLog({
        type: response.parsedLog.type || 'meal',
        input: text,
        parsed: response.parsedLog
      });
    }

  } catch (error) {
    removeTypingIndicator();
    addMessageToUI('assistant',
      `⚠️ Connection error. Make sure the backend is running.\n(${error.message})`
    );
    console.error('Send message error:', error);
  } finally {
    isLoading = false;
    sendBtn.disabled = false;
  }
}

// ── QUICK LOG BUTTONS ─────────────────────────────────────────────────────────

const QUICK_LOG_PROMPTS = {
  meal:       'Log meal: ',
  workout:    'Log workout: ',
  health:     'Log health metric: ',
  supplement: 'Log supplement: ',
  summary:    'Summarize my day so far including all meals, workouts, and supplements.'
};

document.querySelectorAll('.quick-btn').forEach(btn => {
  btn.addEventListener('click', () => {
    const type = btn.dataset.type;
    const prompt = QUICK_LOG_PROMPTS[type];

    if (type === 'summary') {
      // Summary is a full auto-send, no typing needed
      messageInput.value = prompt;
      sendMessage();
    } else {
      // Pre-fill input and focus so user can complete the sentence
      messageInput.value = prompt;
      messageInput.focus();
      // Put cursor at end
      messageInput.setSelectionRange(prompt.length, prompt.length);
    }
  });
});

// ── PHOTO HANDLING ────────────────────────────────────────────────────────────

photoBtn.addEventListener('click', () => photoInput.click());

photoInput.addEventListener('change', (e) => {
  const file = e.target.files[0];
  if (!file) return;

  const reader = new FileReader();
  reader.onload = (event) => {
    // event.target.result = "data:image/jpeg;base64,/9j/4AAQ..."
    const dataUrl = event.target.result;
    const [meta, b64] = dataUrl.split(',');
    currentPhotoB64  = b64;
    currentMediaType = meta.split(':')[1].split(';')[0]; // "image/jpeg"

    // Show preview
    photoPreview.innerHTML = `
      <img src="${dataUrl}" alt="Preview" />
      <button onclick="clearPhoto()">✕</button>`;
    photoPreview.classList.remove('hidden');
  };
  reader.readAsDataURL(file);
});

function clearPhoto() {
  currentPhotoB64  = null;
  currentMediaType = null;
  photoInput.value = '';
  photoPreview.innerHTML = '';
  photoPreview.classList.add('hidden');
}

// ── INPUT BEHAVIOUR ───────────────────────────────────────────────────────────

// Auto-resize textarea as user types
messageInput.addEventListener('input', () => {
  messageInput.style.height = 'auto';
  messageInput.style.height = Math.min(messageInput.scrollHeight, 120) + 'px';
});

// Send on Enter (Shift+Enter for newline)
messageInput.addEventListener('keydown', (e) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault();
    sendMessage();
  }
});

sendBtn.addEventListener('click', sendMessage);

// ── SETTINGS PANEL ────────────────────────────────────────────────────────────

function openSettings() {
  const profile = db.getProfile();
  document.getElementById('s-name').value         = profile.name || '';
  document.getElementById('s-age').value          = profile.age || '';
  document.getElementById('s-sex').value          = profile.sex || '';
  document.getElementById('s-height').value       = profile.height || '';
  document.getElementById('s-weight').value       = profile.weightLbs || '';
  document.getElementById('s-goal-weight').value  = profile.goalWeightLbs || '';
  document.getElementById('s-goals').value        = profile.healthGoals || '';
  document.getElementById('s-conditions').value   = profile.conditions || '';
  document.getElementById('s-calories').value     = profile.calorieTarget || '';
  document.getElementById('s-protein-min').value  = profile.proteinTargetMin || '';
  document.getElementById('s-protein-max').value  = profile.proteinTargetMax || '';

  settingsPanel.classList.remove('hidden');
  settingsOverlay.classList.remove('hidden');
  requestAnimationFrame(() => settingsPanel.classList.add('open'));
}

function closeSettings() {
  settingsPanel.classList.remove('open');
  settingsOverlay.classList.add('hidden');
  setTimeout(() => settingsPanel.classList.add('hidden'), 280);
}

function saveSettings() {
  const profile = {
    name:             document.getElementById('s-name').value.trim(),
    age:              parseInt(document.getElementById('s-age').value) || null,
    sex:              document.getElementById('s-sex').value,
    height:           document.getElementById('s-height').value.trim(),
    weightLbs:        parseFloat(document.getElementById('s-weight').value) || null,
    goalWeightLbs:    parseFloat(document.getElementById('s-goal-weight').value) || null,
    healthGoals:      document.getElementById('s-goals').value.trim(),
    conditions:       document.getElementById('s-conditions').value.trim(),
    calorieTarget:    parseInt(document.getElementById('s-calories').value) || null,
    proteinTargetMin: parseInt(document.getElementById('s-protein-min').value) || null,
    proteinTargetMax: parseInt(document.getElementById('s-protein-max').value) || null
  };

  db.saveProfile(profile);
  closeSettings();

  addMessageToUI('assistant', `✓ Profile saved${profile.name ? ` for ${profile.name}` : ''}. I'll factor in your health goals and targets from now on.`, false);
}

profileBtn.addEventListener('click', openSettings);
closeSettingsBtn.addEventListener('click', closeSettings);
settingsOverlay.addEventListener('click', closeSettings);
saveSettingsBtn.addEventListener('click', saveSettings);

// ── START ─────────────────────────────────────────────────────────────────────

init();
