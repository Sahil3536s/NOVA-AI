/**
 * VoiceControls.jsx — Voice Mode Toggle & Global Speech Controls.
 *
 * Props:
 *   isVoiceMode   {boolean}  - True when Voice Mode is enabled
 *   onToggleVoice {function} - Callback to toggle Voice Mode
 *   isSpeaking    {boolean}  - True when NOVA is currently speaking via TTS
 *   onStopSpeech  {function} - Callback to stop active speech
 */

import './VoiceControls.css';

export default function VoiceControls({
  isVoiceMode,
  onToggleVoice,
  isSpeaking,
  onStopSpeech,
}) {
  return (
    <div className="voice-controls">
      {/* Active Speech Stop Control */}
      {isSpeaking && (
        <button
          type="button"
          className="voice-controls__stop-btn"
          onClick={onStopSpeech}
          title="Stop NOVA from speaking"
          aria-label="Stop NOVA speaking"
        >
          <span className="voice-controls__speaking-dot" />
          <span>NOVA Speaking… Stop ⏹</span>
        </button>
      )}

      {/* Voice Mode Toggle Switch */}
      <button
        type="button"
        id="nova-voice-mode-toggle"
        className={`voice-mode-toggle ${isVoiceMode ? 'voice-mode-toggle--on' : ''}`}
        onClick={onToggleVoice}
        aria-pressed={isVoiceMode}
        title={isVoiceMode ? 'Voice Mode ON (responses spoken)' : 'Voice Mode OFF (text mode)'}
      >
        <span className="voice-mode-toggle__icon">{isVoiceMode ? '🎙️' : '💬'}</span>
        <span className="voice-mode-toggle__text">
          Voice {isVoiceMode ? 'ON' : 'OFF'}
        </span>
      </button>
    </div>
  );
}
