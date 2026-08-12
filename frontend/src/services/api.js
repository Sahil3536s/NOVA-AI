/**
 * api.js — Frontend service for communicating with the Spring Boot backend.
 *
 * Flow: React → Spring Boot (POST /api/chat) → FastAPI AI Agent → Groq LLM → Tool execution → response
 */

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

/**
 * Sends a user message to the Spring Boot backend and returns NOVA's reply + metadata.
 *
 * @param {string} message - The user's message text
 * @param {boolean} confirmed - Optional explicit confirmation flag (for lock_laptop / sensitive tools)
 * @returns {Promise<{ responseText: string, toolUsed?: string, memoryUsed?: boolean, requiresConfirmation?: boolean, steps?: Array, sources?: Array }>}
 * @throws {Error} - Throws a user-friendly error message on failure
 */
export async function sendMessage(message, confirmed = false) {
  const trimmed = message.trim();

  if (!trimmed) {
    throw new Error('Please enter a message before sending.');
  }

  let response;

  try {
    response = await fetch(`${API_BASE_URL}/api/chat`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ message: trimmed, confirmed }),
    });
  } catch (networkError) {
    throw new Error(
      'Cannot connect to NOVA server. Please ensure the backend is running on port 8080.'
    );
  }

  let data;
  try {
    data = await response.json();
  } catch {
    throw new Error('Received an invalid response from the server.');
  }

  if (!response.ok) {
    const serverError = data?.error || data?.detail || `Server error (${response.status})`;
    throw new Error(serverError);
  }

  if (!data.response) {
    throw new Error('NOVA returned an empty response. Please try again.');
  }

  return {
    responseText: data.response,
    toolUsed: data.toolUsed || null,
    memoryUsed: data.memoryUsed || false,
    requiresConfirmation: data.requiresConfirmation || false,
    steps: data.steps || [],
    sources: data.sources || [],
  };
}

// ═══════════════════════════════════════════════════════════════
// Stage 5: Memory API
// ═══════════════════════════════════════════════════════════════

export async function getMemories() {
  const res = await fetch(`${API_BASE_URL}/api/memory`);
  if (!res.ok) throw new Error('Failed to fetch memories');
  return res.json();
}

export async function searchMemories(query) {
  const res = await fetch(`${API_BASE_URL}/api/memory/search?q=${encodeURIComponent(query)}`);
  if (!res.ok) throw new Error('Memory search failed');
  return res.json();
}

export async function createMemory(memoryData) {
  const res = await fetch(`${API_BASE_URL}/api/memory`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(memoryData),
  });
  if (!res.ok) throw new Error('Failed to create memory');
  return res.json();
}

export async function updateMemory(id, memoryData) {
  const res = await fetch(`${API_BASE_URL}/api/memory/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(memoryData),
  });
  if (!res.ok) throw new Error('Failed to update memory');
  return res.json();
}

export async function deleteMemory(id) {
  const res = await fetch(`${API_BASE_URL}/api/memory/${id}`, { method: 'DELETE' });
  if (!res.ok) throw new Error('Failed to delete memory');
  return res.json();
}

export async function clearAllMemories() {
  const res = await fetch(`${API_BASE_URL}/api/memory?confirm=true`, { method: 'DELETE' });
  if (!res.ok) throw new Error('Failed to clear memories');
  return res.json();
}
