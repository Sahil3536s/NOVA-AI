/**
 * AndroidDeviceBar.jsx — React status widget & pairing modal for NOVA Android Companion.
 */

import { useState, useEffect, useCallback } from 'react';
import './AndroidDeviceBar.css';

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export default function AndroidDeviceBar() {
  const [status, setStatus] = useState({ connected: false, deviceName: 'Disconnected', pairingCode: '' });
  const [showPairModal, setShowPairModal] = useState(false);
  const [enteredCode, setEnteredCode] = useState('');
  const [pairingError, setPairingError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const fetchStatus = useCallback(async () => {
    try {
      const res = await fetch(`${API_BASE_URL}/api/android/status`);
      if (res.ok) {
        const data = await res.json();
        setStatus(data);
      }
    } catch {
      // Ignore poll error
    }
  }, []);

  useEffect(() => {
    fetchStatus();
    const interval = setInterval(fetchStatus, 4000);
    return () => clearInterval(interval);
  }, [fetchStatus]);

  const handlePairSubmit = async (e) => {
    e.preventDefault();
    if (!enteredCode.trim() || isSubmitting) return;

    setPairingError(null);
    setIsSubmitting(true);

    try {
      const res = await fetch(`${API_BASE_URL}/api/android/pair`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ pairingCode: enteredCode.trim() }),
      });

      const data = await res.json();

      if (data.success) {
        setShowPairModal(false);
        setEnteredCode('');
        fetchStatus();
      } else {
        setPairingError(data.message || 'Invalid pairing code');
      }
    } catch {
      setPairingError('Failed to connect to backend server');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDisconnect = async () => {
    try {
      await fetch(`${API_BASE_URL}/api/android/disconnect`, { method: 'POST' });
      fetchStatus();
    } catch {
      // Ignore error
    }
  };

  return (
    <div className="android-device-bar">
      {status.connected ? (
        <div className="android-status android-status--connected" title="Android Companion Connected">
          <span className="android-status__dot">🟢</span>
          <span className="android-status__text">📱 {status.deviceName}</span>
          <button
            className="android-status__action"
            onClick={handleDisconnect}
            title="Disconnect Android device"
          >
            Disconnect
          </button>
        </div>
      ) : (
        <div className="android-status android-status--disconnected">
          <span className="android-status__dot">🔴</span>
          <span className="android-status__text">Android Disconnected</span>
          <button
            className="android-status__action"
            onClick={() => setShowPairModal(true)}
            title="Pair Android Companion"
          >
            Pair Device
          </button>
        </div>
      )}

      {/* Pairing Modal */}
      {showPairModal && (
        <div className="pairing-modal-overlay" role="dialog" aria-modal="true">
          <div className="pairing-modal">
            <div className="pairing-modal__header">
              <h3>Pair Android Companion</h3>
              <button className="pairing-modal__close" onClick={() => setShowPairModal(false)}>✕</button>
            </div>

            <p className="pairing-modal__desc">
              Open <strong>NOVA Companion</strong> on your Android phone and enter the 6-digit pairing code displayed on the screen.
            </p>

            <form onSubmit={handlePairSubmit} className="pairing-modal__form">
              <input
                type="text"
                className="pairing-modal__input"
                placeholder="Enter 6-digit code (e.g. 784912)"
                value={enteredCode}
                onChange={(e) => setEnteredCode(e.target.value)}
                maxLength={6}
                autoFocus
              />

              {pairingError && <p className="pairing-modal__error">{pairingError}</p>}

              <div className="pairing-modal__actions">
                <button type="button" className="pairing-modal__btn-cancel" onClick={() => setShowPairModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="pairing-modal__btn-submit" disabled={isSubmitting || enteredCode.length < 6}>
                  {isSubmitting ? 'Verifying…' : 'Pair Device'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
