/**
 * Message.jsx — A single chat bubble in the conversation.
 *
 * Props:
 *   role                {string}   - 'user' or 'assistant'
 *   content             {string}   - The message text
 *   timestamp           {Date}     - When the message was sent
 *   toolUsed            {string}   - Optional tool name executed by agent
 *   memoryUsed          {boolean}  - True when NOVA used stored memories (Stage 5)
 *   sources             {Array}    - Web search source cards [{title, url, snippet, source}] (Stage 6)
 *   onSpeak             {function} - Called to speak this message via TTS
 *   onStopSpeak         {function} - Called to stop active speech
 *   isCurrentlySpeaking {boolean}  - True if this message is currently being spoken
 */

import './Message.css';

/** Format a Date object as HH:MM */
function formatTime(date) {
  return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

/** Format raw tool name to human-readable label */
function formatToolName(name) {
  switch (name) {
    case 'calculator':        return 'Calculator';
    case 'get_current_datetime': return 'Date & Time';
    case 'summarize_text':    return 'Text Summarizer';
    case 'open_app':          return 'Open App';
    case 'set_media_volume':  return 'Media Volume';
    case 'media_play_pause':  return 'Media Play/Pause';
    case 'flashlight':        return 'Flashlight';
    case 'web_search':        return 'Web Search';
    default:                  return name;
  }
}

/** Tool badge icon map */
function toolIcon(name) {
  if (name === 'web_search') return '🌐';
  return '⚡';
}

/** NOVA avatar — a stylized "N" badge */
function NovaAvatar() {
  return (
    <div className="message__avatar message__avatar--nova" aria-hidden="true">
      N
    </div>
  );
}

/**
 * Stage 6: Source card — renders a single web search source as a clickable link.
 * Opens in a new tab with safe rel="noopener noreferrer".
 */
function SourceCard({ source }) {
  const { title, url, source: domain } = source;
  if (!url) return null;

  return (
    <a
      href={url}
      target="_blank"
      rel="noopener noreferrer"
      className="source-card"
      title={url}
      aria-label={`Open source: ${title || domain}`}
    >
      <span className="source-card__domain" aria-hidden="true">🔗</span>
      <span className="source-card__text">
        <span className="source-card__title">{title || domain}</span>
        <span className="source-card__source">{domain}</span>
      </span>
    </a>
  );
}

export default function Message({
  role,
  content,
  timestamp,
  toolUsed,
  memoryUsed = false,
  sources = [],
  steps = [],
  onSpeak,
  onStopSpeak,
  isCurrentlySpeaking,
}) {

  const isUser = role === 'user';
  const hasWebSources = !isUser && sources && sources.length > 0;

  return (
    <div
      className={`message message--${isUser ? 'user' : 'assistant'}`}
      role="listitem"
    >
      {!isUser && <NovaAvatar />}

      <div className="message__body">
        {/* Tool Indicator Badge */}
        {!isUser && toolUsed && (
          <div
            className={`message__tool-badge ${toolUsed === 'web_search' ? 'message__web-badge' : ''}`}
            title={`Executed tool: ${toolUsed}`}
          >
            <span className="message__tool-icon">{toolIcon(toolUsed)}</span>
            <span>Used {formatToolName(toolUsed)}</span>
          </div>
        )}

        {/* Memory Badge (Stage 5) */}
        {!isUser && memoryUsed && (
          <div className="message__tool-badge message__memory-badge" title="NOVA used your stored memories">
            <span className="message__tool-icon">🧠</span>
            <span>Memory used</span>
          </div>
        )}

        {/* Message bubble */}
        <div className="message__bubble">
          {content.split('\n').map((line, i) =>
            line ? (
              <span key={i}>
                {line}
                <br />
              </span>
            ) : (
              <br key={i} />
            )
          )}
        </div>

        {/* Stage 3: Multi-Step Execution Plan Cards */}
        {!isUser && steps && steps.length > 0 && (
          <div className="message__multi-steps">
            <p className="message__multi-steps-label">⚡ Execution Plan</p>
            <div className="message__steps-list">
              {steps.map((step, i) => (
                <div key={i} className={`message__step-card message__step-card--${step.success ? 'success' : 'failed'}`}>
                  <span className="message__step-status">{step.success ? '✓' : '❌'}</span>
                  <span className="message__step-tool">{formatToolName(step.tool)}</span>
                  <span className="message__step-args">
                    {step.arguments ? JSON.stringify(step.arguments) : ''}
                  </span>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Stage 6: Source cards below bubble */}
        {hasWebSources && (
          <div className="message__sources" aria-label="Web sources">
            <p className="message__sources-label">Sources</p>
            <div className="message__sources-list">
              {sources.map((src, i) => (
                <SourceCard key={i} source={src} />
              ))}
            </div>
          </div>
        )}


        <div className="message__meta">
          {!isUser && <span className="message__sender">NOVA</span>}
          <span className="message__time">{formatTime(timestamp)}</span>

          {/* Speaker TTS Action Button for NOVA messages */}
          {!isUser && (
            <button
              type="button"
              className={`message__tts-btn ${isCurrentlySpeaking ? 'message__tts-btn--active' : ''}`}
              onClick={() => {
                if (isCurrentlySpeaking) {
                  onStopSpeak?.();
                } else {
                  onSpeak?.(content);
                }
              }}
              title={isCurrentlySpeaking ? 'Stop speaking' : 'Read response aloud'}
              aria-label={isCurrentlySpeaking ? 'Stop speaking' : 'Read response aloud'}
            >
              {isCurrentlySpeaking ? '⏹' : '🔊'}
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
