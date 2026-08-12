/**
 * NotificationPanel.jsx — Slide-in drawer for Notification Center (Stage 8).
 */

import { useState, useEffect, useCallback } from 'react';
import {
  fetchNotifications,
  markNotificationRead,
  markAllNotificationsRead,
  deleteNotification
} from '../services/notificationApi';
import './NotificationPanel.css';

export default function NotificationPanel({ isOpen, onClose, onUnreadCountChange }) {
  const [notifications, setNotifications] = useState([]);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);

  const loadNotifications = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const data = await fetchNotifications();
      setNotifications(data);
      const unread = data.filter((n) => !n.read).length;
      onUnreadCountChange?.(unread);
    } catch (err) {
      setError(err.message || 'Failed to load notifications');
    } finally {
      setIsLoading(false);
    }
  }, [onUnreadCountChange]);

  useEffect(() => {
    if (isOpen) {
      loadNotifications();
    }
  }, [isOpen, loadNotifications]);

  const handleMarkRead = async (id) => {
    try {
      await markNotificationRead(id);
      setNotifications((prev) =>
        prev.map((n) => (n.id === id ? { ...n, read: true } : n))
      );
      onUnreadCountChange?.((prev) => Math.max(0, prev - 1));
    } catch (err) {
      setError('Failed to mark as read');
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllNotificationsRead();
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      onUnreadCountChange?.(0);
    } catch (err) {
      setError('Failed to mark all as read');
    }
  };

  const handleDelete = async (id) => {
    try {
      await deleteNotification(id);
      setNotifications((prev) => {
        const updated = prev.filter((n) => n.id !== id);
        const unread = updated.filter((n) => !n.read).length;
        onUnreadCountChange?.(unread);
        return updated;
      });
    } catch (err) {
      setError('Failed to delete notification');
    }
  };

  const getTypeIcon = (type) => {
    switch (type) {
      case 'PRE_REMINDER': return '⏰';
      case 'OVERDUE':      return '⚠️';
      case 'DAILY_SUMMARY': return '☀️';
      case 'SYSTEM':       return '⚙️';
      default:             return '🔔';
    }
  };

  if (!isOpen) return null;

  return (
    <>
      <div className="notif-panel-backdrop" onClick={onClose} aria-hidden="true" />
      <aside className="notif-panel" role="dialog" aria-label="Notification Center">
        <div className="notif-panel__header">
          <div className="notif-panel__title-group">
            <span className="notif-panel__icon">🔔</span>
            <h2>Notification Center</h2>
          </div>
          <button className="notif-panel__close-btn" onClick={onClose} aria-label="Close notifications">
            ✕
          </button>
        </div>

        <div className="notif-panel__actions">
          <button className="notif-btn notif-btn--icon" onClick={loadNotifications} title="Refresh">
            🔄 Refresh
          </button>
          {notifications.some((n) => !n.read) && (
            <button className="notif-btn notif-btn--primary" onClick={handleMarkAllRead}>
              ✓ Mark All Read
            </button>
          )}
        </div>

        <div className="notif-panel__content">
          {error && <div className="notif-error">{error}</div>}

          {isLoading ? (
            <div className="notif-loading">Loading notifications...</div>
          ) : notifications.length === 0 ? (
            <div className="notif-empty">
              <span className="empty-icon">🔕</span>
              <p>No notifications yet.</p>
              <small>NOVA will notify you of upcoming reminders and task warnings.</small>
            </div>
          ) : (
            <ul className="notif-list">
              {notifications.map((n) => (
                <li key={n.id} className={`notif-item ${!n.read ? 'notif-item--unread' : ''}`}>
                  <span className="notif-item__type-icon">{getTypeIcon(n.type)}</span>
                  <div className="notif-item__body">
                    <div className="notif-item__title-row">
                      <span className="notif-item__title">{n.title}</span>
                      {!n.read && <span className="unread-dot" title="Unread" />}
                    </div>
                    <p className="notif-item__msg">{n.message}</p>
                    <span className="notif-item__time">
                      {new Date(n.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </span>
                  </div>

                  <div className="notif-item__actions">
                    {!n.read && (
                      <button
                        className="notif-action-btn"
                        onClick={() => handleMarkRead(n.id)}
                        title="Mark as Read"
                      >
                        ✓
                      </button>
                    )}
                    <button
                      className="notif-action-btn notif-action-btn--delete"
                      onClick={() => handleDelete(n.id)}
                      title="Delete Notification"
                    >
                      🗑️
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>
      </aside>
    </>
  );
}
