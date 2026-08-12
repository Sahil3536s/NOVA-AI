/**
 * MemoryPanel.jsx — Slide-in panel for viewing, searching, and managing NOVA's memories.
 *
 * Features:
 * - Real-time search
 * - Type-badge color coding (PREFERENCE, PERSONAL, PROJECT, CONVERSATION)
 * - Importance indicator (1-5 dots)
 * - Delete individual memory with confirmation
 * - Clear all memories with two-step confirmation
 * - Refresh button
 * - Empty state and error state
 */

import { useState, useEffect, useCallback } from 'react';
import {
  getMemories,
  searchMemories,
  deleteMemory,
  clearAllMemories,
} from '../services/api';
import './MemoryPanel.css';

// ── Type badge colors ────────────────────────────────────────

const TYPE_LABELS = {
  PREFERENCE: 'Preference',
  PERSONAL: 'Personal',
  PROJECT: 'Project',
  CONVERSATION: 'Conversation',
};

/** Renders importance as filled dots (●) up to 5 */
function ImportanceDots({ level }) {
  return (
    <span className="memory-item__importance" aria-label={`Importance: ${level} of 5`}>
      {Array.from({ length: 5 }, (_, i) => (
        <span
          key={i}
          className={`memory-item__dot ${i < level ? 'memory-item__dot--filled' : ''}`}
        />
      ))}
    </span>
  );
}

/** Formats a local datetime string */
function formatDate(dateStr) {
  if (!dateStr) return '';
  try {
    return new Date(dateStr).toLocaleDateString('en-IN', {
      day: 'numeric',
      month: 'short',
      year: 'numeric',
    });
  } catch {
    return '';
  }
}

export default function MemoryPanel({ isOpen, onClose }) {
  const [memories, setMemories] = useState([]);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [deletingId, setDeletingId] = useState(null); // ID pending delete confirmation
  const [clearConfirmStep, setClearConfirmStep] = useState(0); // 0=idle, 1=ask, 2=clearing

  // ── Load memories ────────────────────────────────────────────

  const loadMemories = useCallback(async (query = '') => {
    setIsLoading(true);
    setError(null);
    try {
      const data = query.trim()
        ? await searchMemories(query.trim())
        : await getMemories();
      setMemories(data);
    } catch (err) {
      setError('Could not load memories. Is the backend running?');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    if (isOpen) {
      loadMemories(searchQuery);
    }
  }, [isOpen, loadMemories]); // eslint-disable-line

  // Debounced search
  useEffect(() => {
    if (!isOpen) return;
    const timer = setTimeout(() => loadMemories(searchQuery), 300);
    return () => clearTimeout(timer);
  }, [searchQuery, isOpen, loadMemories]);

  // ── Delete ───────────────────────────────────────────────────

  const handleDeleteClick = (id) => {
    setDeletingId(id);
  };

  const handleDeleteConfirm = async (id) => {
    try {
      await deleteMemory(id);
      setMemories((prev) => prev.filter((m) => m.id !== id));
      setDeletingId(null);
    } catch {
      setError('Failed to delete memory. Please try again.');
      setDeletingId(null);
    }
  };

  // ── Clear all ────────────────────────────────────────────────

  const handleClearAll = async () => {
    if (clearConfirmStep === 0) {
      setClearConfirmStep(1);
      return;
    }
    if (clearConfirmStep === 1) {
      setClearConfirmStep(2);
      try {
        await clearAllMemories();
        setMemories([]);
        setClearConfirmStep(0);
      } catch {
        setError('Failed to clear memories. Please try again.');
        setClearConfirmStep(0);
      }
    }
  };

  // ── Render ───────────────────────────────────────────────────

  if (!isOpen) return null;

  const hasMemories = memories.length > 0;

  return (
    <>
      {/* Overlay backdrop */}
      {/* eslint-disable-next-line jsx-a11y/click-events-have-key-events, jsx-a11y/no-static-element-interactions */}
      <div className="memory-overlay" onClick={onClose} aria-hidden="true" />

      {/* Slide-in panel */}
      <aside className="memory-panel" role="complementary" aria-label="NOVA Memory Manager">

        {/* ── Header ── */}
        <div className="memory-panel__header">
          <div className="memory-panel__title-row">
            <div className="memory-panel__icon" aria-hidden="true">🧠</div>
            <div>
              <h2 className="memory-panel__title">Memory</h2>
              <p className="memory-panel__subtitle">
                {hasMemories
                  ? `${memories.length} stored ${memories.length === 1 ? 'memory' : 'memories'}`
                  : 'No memories stored'}
              </p>
            </div>
          </div>

          <div className="memory-panel__header-actions">
            <button
              className="memory-panel__refresh"
              onClick={() => loadMemories(searchQuery)}
              aria-label="Refresh memories"
              title="Refresh"
            >
              ↻
            </button>
            <button
              className="memory-panel__close"
              onClick={onClose}
              aria-label="Close memory panel"
            >
              ✕
            </button>
          </div>
        </div>

        {/* ── Search ── */}
        <div className="memory-panel__search-row">
          <div className="memory-panel__search-wrap">
            <span className="memory-panel__search-icon" aria-hidden="true">🔍</span>
            <input
              className="memory-panel__search"
              type="text"
              placeholder="Search memories…"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              aria-label="Search memories"
            />
            {searchQuery && (
              <button
                className="memory-panel__search-clear"
                onClick={() => setSearchQuery('')}
                aria-label="Clear search"
              >
                ✕
              </button>
            )}
          </div>
        </div>

        {/* ── Error ── */}
        {error && (
          <div className="memory-panel__error" role="alert">
            {error}
            <button onClick={() => setError(null)} aria-label="Dismiss error">✕</button>
          </div>
        )}

        {/* ── Content ── */}
        <div className="memory-panel__content">
          {isLoading ? (
            <div className="memory-panel__loading" aria-live="polite">
              <div className="memory-panel__spinner" aria-hidden="true" />
              <span>Loading memories…</span>
            </div>
          ) : !hasMemories ? (
            <div className="memory-panel__empty" aria-label="No memories">
              <div className="memory-panel__empty-icon" aria-hidden="true">💭</div>
              <p className="memory-panel__empty-title">
                {searchQuery ? 'No matching memories' : 'No memories yet'}
              </p>
              <p className="memory-panel__empty-hint">
                {searchQuery
                  ? 'Try a different search term.'
                  : 'Tell NOVA to "remember" something and it will appear here.'}
              </p>
            </div>
          ) : (
            <ul className="memory-panel__list" role="list">
              {memories.map((memory) => (
                <li key={memory.id} className="memory-item" role="listitem">
                  <div className="memory-item__top">
                    <span className={`memory-item__type memory-item__type--${memory.type.toLowerCase()}`}>
                      {TYPE_LABELS[memory.type] || memory.type}
                    </span>
                    <ImportanceDots level={memory.importance} />
                  </div>

                  <p className="memory-item__key">{memory.key.replace(/_/g, ' ')}</p>
                  <p className="memory-item__value">{memory.value}</p>

                  <div className="memory-item__bottom">
                    <span className="memory-item__date">
                      {formatDate(memory.updatedAt)}
                    </span>

                    {deletingId === memory.id ? (
                      <div className="memory-item__confirm">
                        <span>Delete?</span>
                        <button
                          className="memory-item__confirm-yes"
                          onClick={() => handleDeleteConfirm(memory.id)}
                          aria-label="Confirm delete"
                        >
                          Yes
                        </button>
                        <button
                          className="memory-item__confirm-no"
                          onClick={() => setDeletingId(null)}
                          aria-label="Cancel delete"
                        >
                          No
                        </button>
                      </div>
                    ) : (
                      <button
                        className="memory-item__delete"
                        onClick={() => handleDeleteClick(memory.id)}
                        aria-label={`Delete memory: ${memory.value}`}
                        title="Delete"
                      >
                        🗑
                      </button>
                    )}
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>

        {/* ── Footer: Clear All ── */}
        {hasMemories && (
          <div className="memory-panel__footer">
            {clearConfirmStep === 0 && (
              <button
                className="memory-panel__clear-btn"
                onClick={handleClearAll}
                aria-label="Clear all memories"
              >
                Clear All Memories
              </button>
            )}
            {clearConfirmStep === 1 && (
              <div className="memory-panel__clear-confirm">
                <span>Delete all {memories.length} memories permanently?</span>
                <button
                  className="memory-panel__clear-yes"
                  onClick={handleClearAll}
                >
                  Delete All
                </button>
                <button
                  className="memory-panel__clear-cancel"
                  onClick={() => setClearConfirmStep(0)}
                >
                  Cancel
                </button>
              </div>
            )}
            {clearConfirmStep === 2 && (
              <div className="memory-panel__clearing">
                <div className="memory-panel__spinner" aria-hidden="true" />
                <span>Clearing…</span>
              </div>
            )}
          </div>
        )}
      </aside>
    </>
  );
}
