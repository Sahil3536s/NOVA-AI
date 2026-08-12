/**
 * DesktopDeviceBar.jsx — React status widget for NOVA Windows Desktop Agent (Stage 1).
 */

import { useState, useEffect, useCallback } from 'react';
import './DesktopDeviceBar.css';

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export default function DesktopDeviceBar() {
  const [status, setStatus] = useState({
    connected: false,
    deviceName: 'Disconnected',
    operatingSystem: 'N/A',
    agentVersion: 'N/A',
  });
  const [testResult, setTestResult] = useState(null);
  const [isTesting, setIsTesting] = useState(false);

  const fetchStatus = useCallback(async () => {
    try {
      const res = await fetch(`${API_BASE_URL}/api/desktop/status`);
      if (res.ok) {
        const data = await res.json();
        setStatus(data);
      }
    } catch {
      // Ignore poll errors
    }
  }, []);

  useEffect(() => {
    fetchStatus();
    const interval = setInterval(fetchStatus, 4000);
    return () => clearInterval(interval);
  }, [fetchStatus]);

  const handleTestConnection = async () => {
    setIsTesting(true);
    setTestResult(null);

    try {
      const res = await fetch(`${API_BASE_URL}/api/desktop/ping`, {
        method: 'POST',
      });
      const data = await res.json();

      if (data.success) {
        setTestResult({ success: true, message: 'Connection successful' });
      } else {
        setTestResult({ success: false, message: data.message || 'Test failed' });
      }
    } catch {
      setTestResult({ success: false, message: 'Backend unreachable' });
    } finally {
      setIsTesting(false);
      setTimeout(() => setTestResult(null), 4000);
    }
  };

  return (
    <div className="desktop-device-bar">
      {status.connected ? (
        <div className="desktop-status desktop-status--connected" title={`Device: ${status.deviceName} | OS: ${status.operatingSystem} | Ver: ${status.agentVersion}`}>
          <span className="desktop-status__dot">🟢</span>
          <span className="desktop-status__text">💻 {status.deviceName}</span>
          <span className="desktop-status__info">({status.operatingSystem} v{status.agentVersion})</span>

          <button
            className="desktop-status__action"
            onClick={handleTestConnection}
            disabled={isTesting}
            title="Test end-to-end ping/pong with Desktop Agent"
          >
            {isTesting ? 'Pinging...' : 'Test Connection'}
          </button>
        </div>
      ) : (
        <div className="desktop-status desktop-status--disconnected">
          <span className="desktop-status__dot">🔴</span>
          <span className="desktop-status__text">Laptop Disconnected</span>
        </div>
      )}

      {testResult && (
        <div className={`desktop-toast desktop-toast--${testResult.success ? 'success' : 'error'}`}>
          {testResult.success ? '✅ ' : '❌ '}{testResult.message}
        </div>
      )}
    </div>
  );
}
