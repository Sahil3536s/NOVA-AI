# NOVA — AI Personal Operating System

NOVA is a proactive, context-aware AI Personal Operating System designed to seamlessly bridge user intent across web interfaces, local desktop agent capabilities, Android companion devices, contextual memory, task management, and web research.

---

## Key Capabilities

- **Multi-Step AI Agent Engine**: Execute complex, multi-action user requests sequentially with status tracking, max-step limits, and failure stopping.
- **Windows Desktop Agent**: Control local Windows applications, monitor system performance metrics (CPU, RAM), adjust volume, control media, launch browsers, and manage device state securely via WebSockets.
- **Android Companion Integration**: Connect Android mobile devices over local Wi-Fi to trigger camera flashlight, adjust phone volume, control media playback, and open allowed applications.
- **Proactive Context Engine**: Contextually evaluate active tasks, upcoming events, and user preferences to deliver timely notifications.
- **Web Research Integration**: Execute real-time web searches with source citations and natural language synthesis.
- **Personal Memory System**: Store, search, and automatically recall personal facts, preferences, and user context.
- **Voice & Conversational Interface**: Integrated Speech-to-Text (STT) and natural Text-to-Speech (TTS) engine.
- **Strict Allowlist & Security Model**: Built on double-layer parameter validation, strict application allowlists, time-to-live command expiration, and zero arbitrary shell execution.

---

## System Architecture

```
                    USER INTERFACE & EXPERIENCE
       ┌──────────────────────────────────────────────────┐
       │   React + Vite Modern Web Application (Port 5173)│
       │   • Multi-Step Execution Cards                    │
       │   • Memory & Task Panels                         │
       │   • Desktop & Android Device Indicators          │
       └────────────────────────┬─────────────────────────┘
                                │ REST / WebSockets
                                ▼
                       CORE BACKEND SERVICE
       ┌──────────────────────────────────────────────────┐
       │     Spring Boot Backend Server (Port 8080)       │
       │   • Agent Service & Multi-Step Execution Loop    │
       │   • Memory Engine & Task Scheduler               │
       │   • Security Allowlist & Command Validator       │
       │   • Desktop (/ws/desktop) & Android Gateway      │
       └──────────────┬────────────────────┬──────────────┘
                      │                    │
                      ▼                    ▼
             AI & LLM SERVICE     EXECUTION CLIENTS
       ┌────────────────────────┐  ┌───────────────────────┐
       │ FastAPI Service (8000) │  │ Windows Desktop Agent │
       │ • Tool Plan Generator  │  │ • Safe Windows Tools  │
       │ • Response Synthesizer │  ├───────────────────────┤
       │ • Groq LLM Engine      │  │ Android Companion App │
       └────────────────────────┘  │ • Safe Phone Tools    │
                                   └───────────────────────┘
```

---

## Security Model

1. **Zero Arbitrary Code Execution**: No `exec()`, `eval()`, `os.system()`, CMD, or PowerShell execution allowed anywhere in the system.
2. **Double-Layer Validation**: Parameters are validated on both the host backend and execution client prior to execution.
3. **Application Allowlist**: Laptop and phone app launching is strictly restricted to pre-configured binary candidate paths and package identifiers.
4. **Action Confirmation Guard**: Sensitive state changes (such as workstation locking) require explicit user confirmation.
5. **Time-To-Live Expiration**: WebSocket commands expire within a strict TTL window to prevent stale execution.

---

## Folder Structure

```
NOVA AI/
├── frontend/         # React + Vite web dashboard & chat interface
├── backend/          # Spring Boot core backend server & orchestration
├── ai-service/       # FastAPI LLM service & tool planning engine
├── desktop-agent/    # Python Windows desktop client agent
├── android/          # Native Kotlin Android companion app source
└── nova-companion/   # Expo / React Native mobile companion workspace
```

---

## Getting Started

### Prerequisites
- Node.js (v18+)
- Java JDK 17+
- Maven 3.9+
- Python 3.10+
- Android Studio (optional for mobile companion)

### 1. Start the AI Service
```powershell
cd ai-service
pip install -r requirements.txt
python -m uvicorn app.main:app --reload --port 8000
```

### 2. Start the Backend Server
```powershell
cd backend
mvn spring-boot:run
```

### 3. Start the Desktop Agent
```powershell
cd desktop-agent
pip install -r requirements.txt
python agent.py
```

### 4. Start the Web Dashboard
```powershell
cd frontend
npm install
npm run dev
```

---

## Automated Test Verification

The system includes a comprehensive integration test suite covering tool execution, security allowlists, task scheduling, memory retrieval, search integration, and multi-step agent planning.

Run backend verification tests:
```powershell
cd backend
mvn clean test
```
