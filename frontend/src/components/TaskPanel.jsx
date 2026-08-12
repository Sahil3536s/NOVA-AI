/**
 * TaskPanel.jsx — Slide-in panel for managing NOVA tasks and reminders (Stage 7).
 */

import { useState, useEffect, useCallback } from 'react';
import { fetchTasks, createTask, completeTask, cancelTask, deleteTask, deleteAllTasks } from '../services/taskApi';
import CreateTaskModal from './CreateTaskModal';
import './TaskPanel.css';

export default function TaskPanel({ isOpen, onClose }) {
  const [tasks, setTasks] = useState([]);
  const [filter, setFilter] = useState('ALL'); // ALL, PENDING, COMPLETED
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);
  const [isModalOpen, setIsModalOpen] = useState(false);

  const loadTasks = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const data = await fetchTasks();
      setTasks(data);
    } catch (err) {
      setError(err.message || 'Failed to load tasks');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    if (isOpen) {
      loadTasks();
    }
  }, [isOpen, loadTasks]);

  const handleCreateTask = async (taskData) => {
    await createTask(taskData);
    await loadTasks();
  };

  const handleComplete = async (id) => {
    try {
      await completeTask(id);
      setTasks((prev) =>
        prev.map((t) => (t.id === id ? { ...t, status: 'COMPLETED' } : t))
      );
    } catch (err) {
      setError('Failed to complete task');
    }
  };

  const handleCancel = async (id) => {
    try {
      await cancelTask(id);
      setTasks((prev) =>
        prev.map((t) => (t.id === id ? { ...t, status: 'CANCELLED' } : t))
      );
    } catch (err) {
      setError('Failed to cancel task');
    }
  };

  const handleDelete = async (id) => {
    try {
      await deleteTask(id);
      setTasks((prev) => prev.filter((t) => t.id !== id));
    } catch (err) {
      setError('Failed to delete task');
    }
  };

  const handleClearAll = async () => {
    if (!window.confirm('Are you sure you want to delete all tasks and reminders?')) return;
    try {
      await deleteAllTasks();
      setTasks([]);
    } catch (err) {
      setError('Failed to clear tasks');
    }
  };

  const filteredTasks = tasks.filter((t) => {
    if (filter === 'PENDING') return t.status === 'PENDING';
    if (filter === 'COMPLETED') return t.status === 'COMPLETED';
    return true;
  });

  if (!isOpen) return null;

  return (
    <>
      <div className="task-panel-backdrop" onClick={onClose} aria-hidden="true" />
      <aside className="task-panel" role="dialog" aria-label="Task Manager">
        {/* Header */}
        <div className="task-panel__header">
          <div className="task-panel__title-group">
            <span className="task-panel__icon">📅</span>
            <h2>Task & Reminder Manager</h2>
          </div>
          <button className="task-panel__close-btn" onClick={onClose} aria-label="Close tasks">
            ✕
          </button>
        </div>

        {/* Action bar */}
        <div className="task-panel__actions">
          <button className="task-btn task-btn--primary" onClick={() => setIsModalOpen(true)}>
            + Create Reminder
          </button>
          <button className="task-btn task-btn--icon" onClick={loadTasks} title="Refresh">
            🔄
          </button>
          {tasks.length > 0 && (
            <button className="task-btn task-btn--danger" onClick={handleClearAll} title="Clear All">
              🗑️ Clear
            </button>
          )}
        </div>

        {/* Filters */}
        <div className="task-panel__filters">
          <button
            className={`filter-chip ${filter === 'ALL' ? 'filter-chip--active' : ''}`}
            onClick={() => setFilter('ALL')}
          >
            All ({tasks.length})
          </button>
          <button
            className={`filter-chip ${filter === 'PENDING' ? 'filter-chip--active' : ''}`}
            onClick={() => setFilter('PENDING')}
          >
            Pending ({tasks.filter((t) => t.status === 'PENDING').length})
          </button>
          <button
            className={`filter-chip ${filter === 'COMPLETED' ? 'filter-chip--active' : ''}`}
            onClick={() => setFilter('COMPLETED')}
          >
            Completed ({tasks.filter((t) => t.status === 'COMPLETED').length})
          </button>
        </div>

        {/* Content list */}
        <div className="task-panel__content">
          {error && <div className="task-panel__error">{error}</div>}

          {isLoading ? (
            <div className="task-panel__loading">Loading tasks...</div>
          ) : filteredTasks.length === 0 ? (
            <div className="task-panel__empty">
              <span className="empty-icon">⏰</span>
              <p>No tasks or reminders found.</p>
              <small>Use chat ("Remind me to study at 7 PM") or click "+ Create Reminder"</small>
            </div>
          ) : (
            <ul className="task-list">
              {filteredTasks.map((t) => (
                <li key={t.id} className={`task-item task-item--${t.status.toLowerCase()}`}>
                  <div className="task-item__main">
                    <div className="task-item__title-row">
                      <span className="task-item__title">{t.title}</span>
                      <span className={`task-badge task-badge--${t.status.toLowerCase()}`}>
                        {t.status}
                      </span>
                    </div>

                    {t.description && <p className="task-item__desc">{t.description}</p>}

                    <div className="task-item__meta">
                      <span className="task-meta__time">⏰ {t.scheduledAtFormatted}</span>
                      {t.recurrence && t.recurrence !== 'NONE' && (
                        <span className="task-meta__recurrence">🔁 {t.recurrence}</span>
                      )}
                      <span className="task-meta__type">{t.taskType}</span>
                    </div>
                  </div>

                  <div className="task-item__actions">
                    {t.status === 'PENDING' && (
                      <>
                        <button
                          className="action-btn action-btn--complete"
                          onClick={() => handleComplete(t.id)}
                          title="Mark Complete"
                        >
                          ✓
                        </button>
                        <button
                          className="action-btn action-btn--cancel"
                          onClick={() => handleCancel(t.id)}
                          title="Cancel Reminder"
                        >
                          🚫
                        </button>
                      </>
                    )}
                    <button
                      className="action-btn action-btn--delete"
                      onClick={() => handleDelete(t.id)}
                      title="Delete Task"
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

      <CreateTaskModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onCreate={handleCreateTask}
      />
    </>
  );
}
