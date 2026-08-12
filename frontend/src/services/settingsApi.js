/**
 * settingsApi.js — API client for NOVA User Settings (Stage 8).
 */

const API_BASE = '/api/settings';

export async function fetchSettings() {
  const res = await fetch(API_BASE);
  if (!res.ok) throw new Error('Failed to fetch settings');
  return res.json();
}

export async function updateSettings(settingsData) {
  const res = await fetch(API_BASE, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(settingsData),
  });
  if (!res.ok) throw new Error('Failed to update settings');
  return res.json();
}
