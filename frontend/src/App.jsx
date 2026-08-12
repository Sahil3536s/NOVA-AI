/**
 * App.jsx — Root component of the NOVA frontend.
 *
 * Stage 8 additions:
 *   - Notification Bell button (🔔) with unread badge
 *   - Settings button (⚙️)
 *   - Slide-in NotificationPanel & SettingsPanel
 *   - STAGE 8 badge
 */

import { useState, useEffect, useCallback } from 'react';
import ChatWindow from './components/ChatWindow';
import VoiceControls from './components/VoiceControls';
import AndroidDeviceBar from './components/AndroidDeviceBar';
import DesktopDeviceBar from './components/DesktopDeviceBar';
import MemoryPanel from './components/MemoryPanel';

import TaskPanel from './components/TaskPanel';
import NotificationPanel from './components/NotificationPanel';
import SettingsPanel from './components/SettingsPanel';
import { fetchUnreadCount } from './services/notificationApi';
import { textToSpeech } from './services/textToSpeech';
import './App.css';

export default function App() {
  const [isVoiceMode, setIsVoiceMode] = useState(false);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [isMemoryOpen, setIsMemoryOpen] = useState(false);
  const [isTaskOpen, setIsTaskOpen] = useState(false);
  const [isNotifOpen, setIsNotifOpen] = useState(false);
  const [isSettingsOpen, setIsSettingsOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);

  const checkUnread = useCallback(async () => {
    try {
      const count = await fetchUnreadCount();
      setUnreadCount(count);
    } catch (err) {
      // Ignore poll failures silently
    }
  }, []);

  useEffect(() => {
    checkUnread();
    const interval = setInterval(checkUnread, 15000);
    return () => clearInterval(interval);
  }, [checkUnread]);

  const handleToggleVoice = useCallback(() => {
    setIsVoiceMode((prev) => {
      const next = !prev;
      if (!next) {
        textToSpeech.stopSpeaking();
        setIsSpeaking(false);
      }
      return next;
    });
  }, []);

  const handleStopSpeech = useCallback(() => {
    textToSpeech.stopSpeaking();
    setIsSpeaking(false);
  }, []);

  return (
    <div className="app">
      {/* ── Header ── */}
      <header className="app__header" role="banner">
        <div className="app__header-inner">
          {/* NOVA logo mark */}
          <div className="app__logo" aria-hidden="true">
            <span className="app__logo-letter">N</span>
          </div>

          {/* Title + subtitle */}
          <div className="app__title-group">
            <h1 className="app__title">
              <span className="gradient-text">NOVA</span>
            </h1>
            <p className="app__subtitle">AI Personal Operating System</p>
          </div>

          {/* Controls */}
          <div className="app__header-controls">
            <DesktopDeviceBar />
            <AndroidDeviceBar />

            <VoiceControls

              isVoiceMode={isVoiceMode}
              onToggleVoice={handleToggleVoice}
              isSpeaking={isSpeaking}
              onStopSpeech={handleStopSpeech}
            />

            {/* Stage 8: Notification Bell */}
            <button
              id="notif-panel-toggle"
              className={`app__memory-btn ${isNotifOpen ? 'app__memory-btn--active' : ''}`}
              onClick={() => setIsNotifOpen((prev) => !prev)}
              aria-label="Open notifications"
              title="Notification Center"
            >
              🔔
              {unreadCount > 0 && <span className="notif-unread-badge">{unreadCount}</span>}
            </button>

            {/* Stage 7: Task Manager Button */}
            <button
              id="task-panel-toggle"
              className={`app__memory-btn ${isTaskOpen ? 'app__memory-btn--active' : ''}`}
              onClick={() => setIsTaskOpen((prev) => !prev)}
              aria-label="Open task manager"
              aria-expanded={isTaskOpen}
              title="Task & Reminder Manager"
            >
              📅
            </button>

            {/* Stage 5: Memory Button */}
            <button
              id="memory-panel-toggle"
              className={`app__memory-btn ${isMemoryOpen ? 'app__memory-btn--active' : ''}`}
              onClick={() => setIsMemoryOpen((prev) => !prev)}
              aria-label="Open memory manager"
              aria-expanded={isMemoryOpen}
              title="Memory Manager"
            >
              🧠
            </button>

            {/* Stage 8: Settings Gear Button */}
            <button
              id="settings-panel-toggle"
              className={`app__memory-btn ${isSettingsOpen ? 'app__memory-btn--active' : ''}`}
              onClick={() => setIsSettingsOpen((prev) => !prev)}
              aria-label="Open settings"
              title="NOVA Settings"
            >
              ⚙️
            </button>

            <div className="app__badge" aria-label="Stage 8">
              STAGE 8
            </div>
          </div>
        </div>
      </header>

      {/* ── Chat ── */}
      <main className="app__main" role="main">
        <ChatWindow
          isVoiceMode={isVoiceMode}
          isSpeaking={isSpeaking}
          setIsSpeaking={setIsSpeaking}
        />
      </main>

      {/* ── Notification Panel (Stage 8) ── */}
      <NotificationPanel
        isOpen={isNotifOpen}
        onClose={() => setIsNotifOpen(false)}
        onUnreadCountChange={setUnreadCount}
      />

      {/* ── Settings Panel (Stage 8) ── */}
      <SettingsPanel
        isOpen={isSettingsOpen}
        onClose={() => setIsSettingsOpen(false)}
      />

      {/* ── Task Panel (Stage 7) ── */}
      <TaskPanel
        isOpen={isTaskOpen}
        onClose={() => setIsTaskOpen(false)}
      />

      {/* ── Memory Panel (Stage 5) ── */}
      <MemoryPanel
        isOpen={isMemoryOpen}
        onClose={() => setIsMemoryOpen(false)}
      />
    </div>
  );
}
