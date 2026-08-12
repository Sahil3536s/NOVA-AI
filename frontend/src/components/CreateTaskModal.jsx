/**
 * CreateTaskModal.jsx — Modal for manually adding a task or reminder.
 */

import { useState } from 'react';
import './CreateTaskModal.css';

export default function CreateTaskModal({ isOpen, onClose, onCreate }) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [taskType, setTaskType] = useState('REMINDER');
  const [scheduledAt, setScheduledAt] = useState('');
  const [recurrence, setRecurrence] = useState('NONE');
  const [error, setError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  if (!isOpen) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!title.trim()) {
      setError('Title is required');
      return;
    }

    setError(null);
    setIsSubmitting(true);

    try {
      await onCreate({
        title: title.trim(),
        description: description.trim() || null,
        taskType,
        scheduledAt: scheduledAt.trim() || 'in 1 hour',
        recurrence,
      });
      // Reset form
      setTitle('');
      setDescription('');
      setScheduledAt('');
      setRecurrence('NONE');
      onClose();
    } catch (err) {
      setError(err.message || 'Failed to create task');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-content" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Create New Reminder / Task</h3>
          <button className="modal-close-btn" onClick={onClose}>✕</button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form">
          {error && <div className="modal-error">{error}</div>}

          <div className="form-group">
            <label htmlFor="task-title">Title *</label>
            <input
              id="task-title"
              type="text"
              placeholder="e.g. Study DSA, Submit assignment"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              required
              autoFocus
            />
          </div>

          <div className="form-group">
            <label htmlFor="task-desc">Description (Optional)</label>
            <textarea
              id="task-desc"
              placeholder="Additional details..."
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              rows={2}
            />
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="task-type">Task Type</label>
              <select
                id="task-type"
                value={taskType}
                onChange={(e) => setTaskType(e.target.value)}
              >
                <option value="REMINDER">Reminder</option>
                <option value="NOTIFICATION">Notification</option>
                <option value="AUTOMATION">Automation</option>
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="task-recurrence">Recurrence</label>
              <select
                id="task-recurrence"
                value={recurrence}
                onChange={(e) => setRecurrence(e.target.value)}
              >
                <option value="NONE">None (One-time)</option>
                <option value="DAILY">Daily</option>
                <option value="WEEKLY">Weekly</option>
                <option value="MONTHLY">Monthly</option>
              </select>
            </div>
          </div>

          <div className="form-group">
            <label htmlFor="task-time">Scheduled Date / Time *</label>
            <input
              id="task-time"
              type="text"
              placeholder="e.g. 'today at 7 PM', 'tomorrow at 9 AM', 'in 30 mins'"
              value={scheduledAt}
              onChange={(e) => setScheduledAt(e.target.value)}
            />
            <small className="form-hint">Accepts expressions like 'today at 7 PM', 'tomorrow at 9 AM', or 'in 30 mins'</small>
          </div>

          <div className="modal-actions">
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
              {isSubmitting ? 'Creating...' : 'Create Reminder'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
