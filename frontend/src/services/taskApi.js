/**
 * taskApi.js — API client for NOVA Task & Reminder Management (Stage 7).
 */

const API_BASE = '/api/tasks';

export async function fetchTasks(status = null) {
  const url = status ? `${API_BASE}?status=${status}` : API_BASE;
  const res = await fetch(url);
  if (!res.ok) throw new Error('Failed to fetch tasks');
  return res.json();
}

export async function createTask(taskData) {
  const res = await fetch(API_BASE, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(taskData),
  });
  if (!res.ok) {
    const errorData = await res.json().catch(() => ({}));
    throw new Error(errorData.error || 'Failed to create task');
  }
  return res.json();
}

export async function completeTask(id) {
  const res = await fetch(`${API_BASE}/${id}/complete`, { method: 'POST' });
  if (!res.ok) throw new Error('Failed to complete task');
  return res.json();
}

export async function cancelTask(id) {
  const res = await fetch(`${API_BASE}/${id}/cancel`, { method: 'POST' });
  if (!res.ok) throw new Error('Failed to cancel task');
  return res.json();
}

export async function deleteTask(id) {
  const res = await fetch(`${API_BASE}/${id}`, { method: 'DELETE' });
  if (!res.ok) throw new Error('Failed to delete task');
  return res.json();
}

export async function deleteAllTasks() {
  const res = await fetch(API_BASE, { method: 'DELETE' });
  if (!res.ok) throw new Error('Failed to clear tasks');
  return res.json();
}
