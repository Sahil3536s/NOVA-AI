/**
 * MicrophoneButton.jsx — Push-to-talk microphone control.
 *
 * States:
 * - idle: 🎤 Ready to listen
 * - listening: 🔴 Listening... (pulsing red indicator)
 * - processing: ⏳ Processing speech...
 * - error: ⚠️ Microphone error
 * - unsupported: 🚫 Browser speech recognition unsupported
 */

import './MicrophoneButton.css';

export default function MicrophoneButton({ state = 'idle', onToggle, disabled }) {
  const isListening = state === 'listening';
  const isProcessing = state === 'processing';
  const isError = state === 'error';
  const isUnsupported = state === 'unsupported';

  const getTitle = () => {
    if (isUnsupported) return 'Voice input not supported in this browser';
    if (isListening) return 'Listening… Click to stop';
    if (isProcessing) return 'Processing speech…';
    if (isError) return 'Microphone error. Click to retry';
    return 'Click to speak';
  };

  return (
    <button
      type="button"
      id="nova-mic-button"
      className={`mic-button mic-button--${state} ${isListening ? 'mic-button--active' : ''}`}
      onClick={onToggle}
      disabled={disabled || isUnsupported || isProcessing}
      aria-label={getTitle()}
      title={getTitle()}
    >
      <div className="mic-button__icon-wrapper">
        {isListening ? (
          <span className="mic-button__pulse" aria-hidden="true" />
        ) : null}

        {isListening ? (
          /* Mic Active / Recording icon */
          <svg className="mic-button__icon mic-button__icon--listening" viewBox="0 0 24 24" fill="currentColor">
            <path d="M12 14c1.66 0 3-1.34 3-3V5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3z" />
            <path d="M17 11c0 2.76-2.24 5-5 5s-5-2.24-5-5H5c0 3.53 2.61 6.43 6 6.92V21h2v-3.08c3.39-.49 6-3.39 6-6.92h-2z" />
          </svg>
        ) : isProcessing ? (
          /* Spinner / Processing icon */
          <svg className="mic-button__icon mic-button__icon--processing spinning" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <circle cx="12" cy="12" r="10" strokeDasharray="32" strokeDashoffset="12" />
          </svg>
        ) : isError ? (
          /* Warning / Error icon */
          <svg className="mic-button__icon mic-button__icon--error" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z" />
            <line x1="12" y1="9" x2="12" y2="13" />
            <line x1="12" y1="17" x2="12.01" y2="17" />
          </svg>
        ) : (
          /* Idle Microphone icon */
          <svg className="mic-button__icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M12 1a3 3 0 0 0-3 3v8a3 3 0 0 0 6 0V4a3 3 0 0 0-3-3z" />
            <path d="M19 10v2a7 7 0 0 1-14 0v-2" />
            <line x1="12" y1="19" x2="12" y2="23" />
            <line x1="8" y1="23" x2="16" y2="23" />
          </svg>
        )}
      </div>

      {isListening && <span className="mic-button__label">Listening…</span>}
    </button>
  );
}
