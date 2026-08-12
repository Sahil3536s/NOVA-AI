/**
 * SettingsPanel.jsx — Slide-in drawer for NOVA Proactive Assistant Settings (Stage 8).
 */

import { useState, useEffect, useCallback } from 'react';
import { fetchSettings, updateSettings } from '../services/settingsApi';
import './SettingsPanel.css';

export default function SettingsPanel({ isOpen, onClose }) {
  const [settings, setSettings] = useState({
    proactiveEnabled: true,
    dailySummaryEnabled: false,
    preReminderMinutes: 30,
    overdueNotificationsEnabled: true,
  });
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);
  const [successMsg, setSuccessMsg] = useState(null);

  const loadSettings = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const data = await fetchSettings();
      setSettings(data);
    } catch (err) {
      setError(err.message || 'Failed to load settings');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    if (isOpen) {
      loadSettings();
    }
  }, [isOpen, loadSettings]);

  const handleToggle = async (key) => {
    const updated = { ...settings, [key]: !settings[key] };
    setSettings(updated);
    try {
      await updateSettings(updated);
      setSuccessMsg('Settings saved');
      setTimeout(() => setSuccessMsg(null), 2000);
    } catch (err) {
      setError('Failed to update settings');
    }
  };

  const handleSelectLeadTime = async (e) => {
    const mins = parseInt(e.target.value, 10);
    const updated = { ...settings, preReminderMinutes: mins };
    setSettings(updated);
    try {
      await updateSettings(updated);
      setSuccessMsg('Settings saved');
      setTimeout(() => setSuccessMsg(null), 2000);
    } catch (err) {
      setError('Failed to update lead time');
    }
  };

  if (!isOpen) return null;

  return (
    <>
      <div className="settings-panel-backdrop" onClick={onClose} aria-hidden="true" />
      <aside className="settings-panel" role="dialog" aria-label="NOVA Settings">
        <div className="settings-panel__header">
          <div className="settings-panel__title-group">
            <span className="settings-panel__icon">⚙️</span>
            <h2>NOVA Settings</h2>
          </div>
          <button className="settings-panel__close-btn" onClick={onClose} aria-label="Close settings">
            ✕
          </button>
        </div>

        <div className="settings-panel__content">
          {error && <div className="settings-alert settings-alert--error">{error}</div>}
          {successMsg && <div className="settings-alert settings-alert--success">{successMsg}</div>}

          {isLoading ? (
            <div className="settings-loading">Loading settings...</div>
          ) : (
            <div className="settings-group-list">
              <div className="settings-section">
                <h3>Proactive Assistant</h3>
                <p className="settings-section__desc">Allow NOVA to monitor tasks and send intelligent pre-reminders and warnings.</p>

                <div className="setting-item">
                  <div className="setting-item__label">
                    <span className="setting-item__title">Proactive Assistant Engine</span>
                    <span className="setting-item__sub">Master toggle for proactive notifications</span>
                  </div>
                  <label className="toggle-switch">
                    <input
                      type="checkbox"
                      checked={settings.proactiveEnabled}
                      onChange={() => handleToggle('proactiveEnabled')}
                    />
                    <span className="toggle-slider" />
                  </label>
                </div>
              </div>

              <div className="settings-section">
                <h3>Task Reminders & Warnings</h3>

                <div className="setting-item">
                  <div className="setting-item__label">
                    <span className="setting-item__title">Reminder Lead Time</span>
                    <span className="setting-item__sub">How early NOVA notifies you before a task</span>
                  </div>
                  <select
                    className="settings-select"
                    value={settings.preReminderMinutes}
                    onChange={handleSelectLeadTime}
                    disabled={!settings.proactiveEnabled}
                  >
                    <option value={15}>15 minutes</option>
                    <option value={30}>30 minutes</option>
                    <option value={45}>45 minutes</option>
                    <option value={60}>1 hour</option>
                  </select>
                </div>

                <div className="setting-item">
                  <div className="setting-item__label">
                    <span className="setting-item__title">Overdue Task Warnings</span>
                    <span className="setting-item__sub">Notify when a task has passed its scheduled time</span>
                  </div>
                  <label className="toggle-switch">
                    <input
                      type="checkbox"
                      checked={settings.overdueNotificationsEnabled}
                      onChange={() => handleToggle('overdueNotificationsEnabled')}
                      disabled={!settings.proactiveEnabled}
                    />
                    <span className="toggle-slider" />
                  </label>
                </div>
              </div>

              <div className="settings-section">
                <h3>Daily Summary</h3>

                <div className="setting-item">
                  <div className="setting-item__label">
                    <span className="setting-item__title">Morning Daily Summary</span>
                    <span className="setting-item__sub">Receive a morning breakdown of your pending tasks for the day</span>
                  </div>
                  <label className="toggle-switch">
                    <input
                      type="checkbox"
                      checked={settings.dailySummaryEnabled}
                      onChange={() => handleToggle('dailySummaryEnabled')}
                      disabled={!settings.proactiveEnabled}
                    />
                    <span className="toggle-slider" />
                  </label>
                </div>
              </div>
            </div>
          )}
        </div>
      </aside>
    </>
  );
}
