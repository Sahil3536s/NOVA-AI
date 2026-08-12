/**
 * notificationApi.js — API client for NOVA Notification Center (Stage 8).
 */

const API_BASE = '/api/notifications';

export async function fetchNotifications() {
  const res = await fetch(API_BASE);
  if (!res.ok) throw new Error('Failed to fetch notifications');
  return res.json();
}

export async function fetchUnreadCount() {
  const res = await fetch(`${API_BASE}/unread-count`);
  if (!res.ok) throw new Error('Failed to fetch unread count');
  const data = await res.json();
  return data.unreadCount || 0;
}

export async function markNotificationRead(id) {
  const res = await fetch(`${API_BASE}/${id}/read`, { method: 'POST' });
  if (!res.ok) throw new Error('Failed to mark notification read');
  return res.json();
}

export async function markAllNotificationsRead() {
  const res = await fetch(`${API_BASE}/read-all`, { method: 'POST' });
  if (!res.ok) throw new Error('Failed to mark all notifications read');
  return res.json();
}

export async function deleteNotification(id) {
  const res = await fetch(`${API_BASE}/${id}`, { method: 'DELETE' });
  if (!res.ok) throw new Error('Failed to delete notification');
  return res.json();
}
