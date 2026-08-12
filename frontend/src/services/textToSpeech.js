/**
 * textToSpeech.js — Browser Text-to-Speech (TTS) Service.
 *
 * Wraps window.speechSynthesis and SpeechSynthesisUtterance.
 * Converts NOVA's responses to spoken audio inside the browser.
 */

class TextToSpeechService {
  constructor() {
    this.synth = typeof window !== 'undefined' ? window.speechSynthesis : null;
    this.currentUtterance = null;
  }

  /**
   * Check if Speech Synthesis is supported in the current browser.
   * @returns {boolean}
   */
  isSupported() {
    return !!this.synth;
  }

  /**
   * Check if speech synthesis is currently speaking.
   * @returns {boolean}
   */
  isSpeaking() {
    return !!(this.synth && (this.synth.speaking || this.synth.pending));
  }

  /**
   * Stops any active or queued speech.
   */
  stopSpeaking() {
    if (this.synth) {
      this.synth.cancel();
    }
    this.currentUtterance = null;
  }

  /**
   * Speaks the provided text response.
   *
   * @param {string} text - Text to speak
   * @param {Object} [callbacks]
   * @param {function} [callbacks.onStart] - Called when speech begins
   * @param {function} [callbacks.onEnd]   - Called when speech finishes
   * @param {function(string)} [callbacks.onError] - Called if speech fails
   */
  speak(text, { onStart, onEnd, onError } = {}) {
    if (!this.isSupported()) {
      onError?.('Text-to-speech is not supported in this browser.');
      return;
    }

    const cleanText = text.trim();
    if (!cleanText) return;

    // Stop any current speech before starting new utterance
    this.stopSpeaking();

    try {
      const utterance = new SpeechSynthesisUtterance(cleanText);
      utterance.lang = 'en-US';
      utterance.rate = 1.0;
      utterance.pitch = 1.0;

      // Select a natural voice if available
      const voices = this.synth.getVoices();
      const preferredVoice = voices.find(
        (v) => v.lang.startsWith('en') && (v.name.includes('Google') || v.name.includes('Natural') || v.name.includes('Samantha') || v.name.includes('Jenny'))
      ) || voices.find((v) => v.lang.startsWith('en'));

      if (preferredVoice) {
        utterance.voice = preferredVoice;
      }

      utterance.onstart = () => {
        onStart?.();
      };

      utterance.onend = () => {
        this.currentUtterance = null;
        onEnd?.();
      };

      utterance.onerror = (event) => {
        this.currentUtterance = null;
        // Canceled speech triggers 'interrupted' or 'canceled' errors, ignore those
        if (event.error !== 'canceled' && event.error !== 'interrupted') {
          onError?.(`Text-to-speech error: ${event.error}`);
        } else {
          onEnd?.();
        }
      };

      this.currentUtterance = utterance;
      this.synth.speak(utterance);

    } catch (err) {
      onError?.(`Failed to play text-to-speech: ${err.message}`);
    }
  }
}

export const textToSpeech = new TextToSpeechService();
