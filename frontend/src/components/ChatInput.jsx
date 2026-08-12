/**
 * ChatInput.jsx — Message input bar at the bottom of the chat.
 *
 * Features:
 * - Controlled textarea
 * - Integrated Push-to-Talk MicrophoneButton
 * - Enter to send, Shift+Enter for newline
 * - Disabled while NOVA is responding
 * - Empty-message guard (client-side, no API call)
 * - Send button with loading state
 *
 * Props:
 *   onSend       {function} - Called with the trimmed message string
 *   isLoading    {boolean}  - True while awaiting NOVA's response
 *   micState     {string}   - 'idle' | 'listening' | 'processing' | 'error' | 'unsupported'
 *   onToggleMic  {function} - Called when mic button is clicked
 *   value        {string}   - Input value
 *   setValue     {function} - Input setter
 */

import { useRef, useEffect } from 'react';
import MicrophoneButton from './MicrophoneButton';
import './ChatInput.css';

/** Send icon SVG */
function SendIcon({ isLoading }) {
  if (isLoading) {
    return (
      <div className="send-icon__dots" aria-hidden="true">
        <span />
        <span />
        <span />
      </div>
    );
  }
  return (
    <svg
      className="send-icon__arrow"
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <line x1="22" y1="2" x2="11" y2="13" />
      <polygon points="22 2 15 22 11 13 2 9 22 2" />
    </svg>
  );
}

export default function ChatInput({
  onSend,
  isLoading,
  micState = 'idle',
  onToggleMic,
  value,
  setValue,
}) {
  const textareaRef = useRef(null);

  // Auto-resize textarea as the user types
  useEffect(() => {
    const textarea = textareaRef.current;
    if (!textarea) return;
    textarea.style.height = 'auto';
    textarea.style.height = `${Math.min(textarea.scrollHeight, 160)}px`;
  }, [value]);

  // Focus the textarea on mount
  useEffect(() => {
    if (!isLoading && micState !== 'listening') {
      textareaRef.current?.focus();
    }
  }, [isLoading, micState]);

  const handleSend = () => {
    const trimmed = value.trim();
    if (!trimmed || isLoading) return;
    onSend(trimmed);
    setValue('');
    if (textareaRef.current) {
      textareaRef.current.style.height = 'auto';
    }
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const canSend = value.trim().length > 0 && !isLoading;

  return (
    <div className="chat-input" role="form" aria-label="Message input">
      <div className={`chat-input__container ${isLoading ? 'chat-input__container--loading' : ''}`}>
        {/* Push-to-Talk Microphone Button */}
        <MicrophoneButton
          state={micState}
          onToggle={onToggleMic}
          disabled={isLoading}
        />

        <textarea
          id="nova-message-input"
          ref={textareaRef}
          className="chat-input__textarea"
          value={value}
          onChange={(e) => setValue(e.target.value)}
          onKeyDown={handleKeyDown}
          placeholder={
            micState === 'listening'
              ? 'Listening to your voice…'
              : isLoading
              ? 'NOVA is thinking…'
              : 'Message NOVA or speak…'
          }
          disabled={isLoading}
          rows={1}
          aria-label="Type your message"
          aria-disabled={isLoading}
          maxLength={10000}
        />

        <button
          id="nova-send-button"
          className={`chat-input__send ${canSend ? 'chat-input__send--active' : ''}`}
          onClick={handleSend}
          disabled={!canSend}
          aria-label={isLoading ? 'Waiting for response' : 'Send message'}
          title={isLoading ? 'Waiting for NOVA…' : 'Send (Enter)'}
        >
          <SendIcon isLoading={isLoading} />
        </button>
      </div>

      <p className="chat-input__hint">
        Press <kbd>Enter</kbd> to send · Click 🎤 to speak · <kbd>Shift+Enter</kbd> for newline
      </p>
    </div>
  );
}
