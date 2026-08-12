/**
 * speechRecognition.js — Browser Speech Recognition (STT) Service.
 *
 * Wraps window.SpeechRecognition / window.webkitSpeechRecognition.
 * Performs browser-native speech-to-text.
 *
 * Privacy & Security:
 * - Operates ONLY when explicitly started by user action (microphone button).
 * - NO audio is recorded, saved, or transmitted to any server.
 * - NO wake-word detection or continuous background listening.
 */

class SpeechRecognitionService {
  constructor() {
    const SpeechRecognition =
      window.SpeechRecognition || window.webkitSpeechRecognition;

    this.SpeechRecognitionClass = SpeechRecognition || null;
    this.recognition = null;
    this.isListening = false;
  }

  /**
   * Check if speech recognition is supported in the current browser.
   * @returns {boolean}
   */
  isSupported() {
    return !!this.SpeechRecognitionClass;
  }

  /**
   * Starts speech recognition.
   *
   * @param {Object} callbacks
   * @param {function} callbacks.onStart    - Called when recognition starts
   * @param {function(string, boolean)} callbacks.onResult - Called with (transcript, isFinal)
   * @param {function} callbacks.onEnd      - Called when recognition ends
   * @param {function(string)} callbacks.onError  - Called with error message
   */
  startListening({ onStart, onResult, onEnd, onError }) {
    if (!this.isSupported()) {
      onError?.('Voice input is not supported in this browser. You can continue using text chat.');
      return;
    }

    // Stop any existing instance
    this.stopListening();

    try {
      this.recognition = new this.SpeechRecognitionClass();
      this.recognition.continuous = false; // Stop after a single utterance
      this.recognition.interimResults = true; // Show live transcription
      this.recognition.lang = 'en-US';

      let finalTranscript = '';

      this.recognition.onstart = () => {
        this.isListening = true;
        onStart?.();
      };

      this.recognition.onresult = (event) => {
        let interimTranscript = '';

        for (let i = event.resultIndex; i < event.results.length; i++) {
          const transcript = event.results[i][0].transcript;
          if (event.results[i].isFinal) {
            finalTranscript += transcript;
          } else {
            interimTranscript += transcript;
          }
        }

        const currentText = finalTranscript || interimTranscript;
        const isFinal = !!finalTranscript;
        onResult?.(currentText, isFinal);
      };

      this.recognition.onerror = (event) => {
        this.isListening = false;
        let userErrorMessage = 'Speech recognition error occurred.';

        switch (event.error) {
          case 'not-allowed':
          case 'permission-denied':
            userErrorMessage = 'Microphone permission denied. Please allow microphone access in your browser settings.';
            break;
          case 'no-speech':
            userErrorMessage = 'No speech was detected. Please try speaking again.';
            break;
          case 'audio-capture':
            userErrorMessage = 'No microphone was found on your device.';
            break;
          case 'network':
            userErrorMessage = 'Speech recognition network error. Ensure internet is connected. If using Brave Browser, enable Google Speech Services under brave://settings/privacy, or use Chrome / MS Edge.';
            break;
          case 'aborted':
            userErrorMessage = 'Speech recognition was stopped.';
            break;
          default:
            userErrorMessage = `Speech recognition error (${event.error}). Please try again.`;
        }

        // Only emit non-aborted errors to avoid spamming UI when user manually cancels
        if (event.error !== 'aborted') {
          onError?.(userErrorMessage);
        }
      };

      this.recognition.onend = () => {
        this.isListening = false;
        onEnd?.();
      };

      this.recognition.start();

    } catch (err) {
      this.isListening = false;
      onError?.(`Failed to start speech recognition: ${err.message}`);
    }
  }

  /**
   * Stops active speech recognition manually.
   */
  stopListening() {
    if (this.recognition) {
      try {
        this.recognition.stop();
      } catch {
        // Ignore if already stopped
      }
      this.recognition = null;
    }
    this.isListening = false;
  }
}

export const speechRecognition = new SpeechRecognitionService();
