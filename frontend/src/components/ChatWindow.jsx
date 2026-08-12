/**
 * ChatWindow.jsx — The main chat conversation area.
 *
 * Responsibilities:
 * - Manages messages array, loading state, error state
 * - Manages Voice Mode (ON/OFF), Mic State (idle, listening, processing, error, unsupported)
 * - Integrates browser Speech Recognition (STT) and Speech Synthesis (TTS)
 * - Automatically sends recognized voice input through existing sendMessage() pipeline
 * - Automatically speaks NOVA's response when Voice Mode is ON
 * - Renders messages with per-message TTS speaker button & tool badges
 */

import { useState, useRef, useEffect, useCallback } from 'react';
import Message from './Message';
import ChatInput from './ChatInput';
import { sendMessage } from '../services/api';
import { speechRecognition } from '../services/speechRecognition';
import { textToSpeech } from '../services/textToSpeech';
import './ChatWindow.css';

/** Loading indicator — three bouncing dots */
function TypingIndicator() {
  return (
    <div className="typing-indicator" role="status" aria-label="NOVA is thinking">
      <div className="typing-indicator__avatar" aria-hidden="true">N</div>
      <div className="typing-indicator__bubble">
        <span />
        <span />
        <span />
      </div>
    </div>
  );
}

/** Error banner displayed when a request fails */
function ErrorBanner({ message, onDismiss }) {
  return (
    <div className="error-banner" role="alert" aria-live="assertive">
      <div className="error-banner__content">
        <svg className="error-banner__icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
          <circle cx="12" cy="12" r="10" />
          <line x1="12" y1="8" x2="12" y2="12" />
          <line x1="12" y1="16" x2="12.01" y2="16" />
        </svg>
        <span>{message}</span>
      </div>
      <button
        className="error-banner__dismiss"
        onClick={onDismiss}
        aria-label="Dismiss error"
        title="Dismiss"
      >
        ✕
      </button>
    </div>
  );
}

/** Empty state — shown before the first message */
function EmptyState() {
  return (
    <div className="empty-state" aria-label="Start a conversation with NOVA">
      <div className="empty-state__logo" aria-hidden="true">
        <span className="empty-state__logo-letter">N</span>
      </div>
      <h2 className="empty-state__title">How can I help you today?</h2>
      <p className="empty-state__subtitle">
        I'm NOVA, your AI assistant. Ask me anything or press 🎤 to speak.
      </p>
      <div className="empty-state__suggestions" aria-label="Example messages">
        {[
          'Calculate 25 * 17',
          'What time is it?',
          'What is machine learning?',
          'Summarize: Quantum computing is a rapidly-emerging technology...',
        ].map((suggestion) => (
          <button
            key={suggestion}
            className="empty-state__suggestion"
            data-suggestion={suggestion}
          >
            {suggestion}
          </button>
        ))}
      </div>
    </div>
  );
}

export default function ChatWindow({ isVoiceMode, isSpeaking, setIsSpeaking }) {
  const [messages, setMessages] = useState([]);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);
  const [inputValue, setInputValue] = useState('');
  const [currentlySpeakingMsgId, setCurrentlySpeakingMsgId] = useState(null);

  // Mic state: 'idle' | 'listening' | 'processing' | 'error' | 'unsupported'
  const [micState, setMicState] = useState(
    speechRecognition.isSupported() ? 'idle' : 'unsupported'
  );

  const bottomRef = useRef(null);

  /** Scroll to the latest message */
  const scrollToBottom = useCallback(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, []);

  useEffect(() => {
    scrollToBottom();
  }, [messages, isLoading, scrollToBottom]);

  /** Speak a specific text message using TTS */
  const handleSpeakMessage = useCallback((text, msgId = null) => {
    if (!textToSpeech.isSupported()) {
      setError('Text-to-speech is not supported in your browser.');
      return;
    }

    setCurrentlySpeakingMsgId(msgId);
    setIsSpeaking(true);

    textToSpeech.speak(text, {
      onStart: () => {
        setIsSpeaking(true);
      },
      onEnd: () => {
        setIsSpeaking(false);
        setCurrentlySpeakingMsgId(null);
      },
      onError: (errMessage) => {
        setIsSpeaking(false);
        setCurrentlySpeakingMsgId(null);
        setError(errMessage);
      },
    });
  }, [setIsSpeaking]);

  /** Stop any active speech */
  const handleStopSpeech = useCallback(() => {
    textToSpeech.stopSpeaking();
    setIsSpeaking(false);
    setCurrentlySpeakingMsgId(null);
  }, [setIsSpeaking]);

  /**
   * Handle sending a message:
   * 1. Add the user message to state
   * 2. Set loading
   * 3. Call the API
   * 4. Add NOVA's response
   * 5. If Voice Mode is ON, automatically play TTS
   */
  const handleSend = useCallback(async (messageText, isConfirmed = false) => {
    const trimmed = messageText.trim();
    if (!trimmed || isLoading) return;

    // Stop any ongoing speech when user sends a new message
    handleStopSpeech();
    setError(null);

    // Add user message unless this is an inline confirmation retry
    if (!isConfirmed) {
      const userMessage = {
        id: `user-${Date.now()}`,
        role: 'user',
        content: trimmed,
        timestamp: new Date(),
      };
      setMessages((prev) => [...prev, userMessage]);
    }
    setIsLoading(true);

    try {
      const { responseText, toolUsed, memoryUsed, steps, sources } = await sendMessage(trimmed, isConfirmed);

      const novaMsgId = `assistant-${Date.now()}`;
      const novaMessage = {
        id: novaMsgId,
        role: 'assistant',
        content: responseText,
        toolUsed: toolUsed,
        memoryUsed: memoryUsed,
        steps: steps || [],
        sources: sources || [],
        timestamp: new Date(),
      };
      setMessages((prev) => [...prev, novaMessage]);

      // Automatically speak response if Voice Mode is ON
      if (isVoiceMode) {
        handleSpeakMessage(responseText, novaMsgId);
      }

    } catch (err) {
      setError(err.message || 'Something went wrong. Please try again.');
    } finally {
      setIsLoading(false);
    }
  }, [isLoading, isVoiceMode, handleSpeakMessage, handleStopSpeech]);


  /**
   * Push-to-Talk Microphone handler
   */
  const handleToggleMic = useCallback(() => {
    if (!speechRecognition.isSupported()) {
      setError('Voice input is not supported in this browser. You can continue using text chat.');
      setMicState('unsupported');
      return;
    }

    // Stop speech if NOVA is currently speaking when user clicks mic
    handleStopSpeech();

    if (micState === 'listening') {
      speechRecognition.stopListening();
      setMicState('idle');
      return;
    }

    setError(null);

    speechRecognition.startListening({
      onStart: () => {
        setMicState('listening');
      },
      onResult: (transcript, isFinal) => {
        setInputValue(transcript);

        if (isFinal) {
          setMicState('processing');
          speechRecognition.stopListening();
          // Automatically send final transcription through pipeline
          handleSend(transcript);
          setInputValue('');
          setMicState('idle');
        }
      },
      onEnd: () => {
        setMicState((prev) => (prev === 'listening' ? 'idle' : prev));
      },
      onError: (errMessage) => {
        setMicState('error');
        setError(errMessage);
        setTimeout(() => setMicState('idle'), 3000);
      },
    });
  }, [micState, handleSend, handleStopSpeech]);

  /** Handle clicking a suggestion chip in the empty state */
  const handleSuggestionClick = (e) => {
    const suggestion = e.target.dataset.suggestion;
    if (suggestion) {
      handleSend(suggestion);
    }
  };

  const hasMessages = messages.length > 0;

  return (
    <div className="chat-window">
      {/* Messages area */}
      <div
        className="chat-window__messages"
        role="list"
        aria-label="Conversation"
        aria-live="polite"
        aria-relevant="additions"
      >
        {/* Empty state or messages */}
        {!hasMessages ? (
          // eslint-disable-next-line jsx-a11y/no-static-element-interactions
          <div onClick={handleSuggestionClick} onKeyDown={() => {}}>
            <EmptyState />
          </div>
        ) : (
          messages.map((msg) => (
            <Message
              key={msg.id}
              role={msg.role}
              content={msg.content}
              toolUsed={msg.toolUsed}
              memoryUsed={msg.memoryUsed}
              sources={msg.sources || []}
              steps={msg.steps || []}
              timestamp={msg.timestamp}
              onSpeak={(text) => handleSpeakMessage(text, msg.id)}
              onStopSpeak={handleStopSpeech}
              isCurrentlySpeaking={currentlySpeakingMsgId === msg.id}
            />

          ))
        )}

        {/* Typing indicator while loading */}
        {isLoading && <TypingIndicator />}

        {/* Scroll anchor */}
        <div ref={bottomRef} aria-hidden="true" />
      </div>

      {/* Error banner */}
      {error && (
        <ErrorBanner
          message={error}
          onDismiss={() => setError(null)}
        />
      )}

      {/* Input bar with mic button */}
      <ChatInput
        onSend={handleSend}
        isLoading={isLoading}
        micState={micState}
        onToggleMic={handleToggleMic}
        value={inputValue}
        setValue={setInputValue}
      />
    </div>
  );
}
